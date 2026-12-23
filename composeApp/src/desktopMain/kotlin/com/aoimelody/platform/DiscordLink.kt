package com.aoimelody.platform

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.aoimelody.core.Discord
import com.aoimelody.core.DiscordPresence
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.FileInputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

/**
 * Conexión con el Discord de escritorio por su canal local (`\\.\pipe\discord-ipc-N`): sin red, cuenta ni clave.
 * Un hilo propio que casi siempre duerme; si Discord no está abierto, lo vuelve a intentar cada [idleMs].
 */
internal class DiscordLink(
    private val pipe: String = """\\.\pipe\discord-ipc-""",
    private val settleMs: Long = 1_000,
    private val gapMs: Long = 4_000,
    private val idleMs: Long = 30_000,
) {
    /** Discord aceptó la conexión. Se lee desde Ajustes. */
    var connected by mutableStateOf(false); private set

    private val lock = Object()
    private var enabled = false
    private var wanted: DiscordPresence? = null
    private var version = 0
    private var worker: Thread? = null

    fun set(on: Boolean, presence: DiscordPresence?) = synchronized(lock) {
        if (on == enabled && presence == wanted) return
        enabled = on
        wanted = presence
        version++
        if (on && worker == null) worker = Thread(::run, "discord").apply { isDaemon = true; start() }
        lock.notifyAll()
    }

    private fun run() {
        var conn: Connection? = null
        var sent = -1
        while (true) {
            val v: Int
            val p: DiscordPresence?
            synchronized(lock) {
                if (enabled && sent == version) lock.wait(idleMs)
                // Saltar varias canciones seguidas cuenta como un solo cambio
                if (enabled && sent != version) lock.wait(settleMs)
                if (!enabled) {
                    worker = null
                    connected = false
                    // Al cerrar el canal, Discord quita la actividad por su cuenta
                    conn?.close()
                    return
                }
                v = version
                p = wanted
            }
            try {
                val c = conn ?: Connection.open(pipe)?.also { conn = it }
                // Se repite aunque no haya cambios: así se nota si Discord se reinició
                c?.request(Discord.command(p, ProcessHandle.current().pid(), UUID.randomUUID().toString()))
                connected = c != null
            } catch (_: IOException) {
                conn?.close()
                conn = null
                connected = false
            }
            sent = v
            // Discord admite 5 cambios cada 20 segundos
            if (conn != null) synchronized(lock) {
                val end = System.nanoTime() + gapMs * 1_000_000
                // Apagarlo no espera: tiene que dejar de verse en el momento
                while (enabled) { val left = (end - System.nanoTime()) / 1_000_000; if (left <= 0) break; lock.wait(left) }
            }
        }
    }

    /** Mensajes: operación y longitud (enteros little-endian) seguidas de un JSON. */
    private class Connection(private val file: RandomAccessFile) {
        private val input = FileInputStream(file.fd)

        fun request(body: JsonObject) {
            write(1, body)
            // Un rechazo de la actividad (evt = ERROR) no corta la conexión: se vuelve a probar con el próximo cambio
            read()
        }

        fun write(op: Int, body: JsonObject) {
            val data = body.toString().encodeToByteArray()
            file.write(ByteBuffer.allocate(8 + data.size).order(ByteOrder.LITTLE_ENDIAN).putInt(op).putInt(data.size).put(data).array())
        }

        fun read(): JsonObject {
            repeat(8) {
                val head = ByteBuffer.wrap(bytes(8)).order(ByteOrder.LITTLE_ENDIAN)
                val op = head.getInt()
                val size = head.getInt()
                if (size !in 0..1_000_000) throw IOException("Respuesta no válida")
                val body = runCatching { Json.parseToJsonElement(bytes(size).decodeToString()).jsonObject }.getOrElse { throw IOException(it) }
                when (op) {
                    1 -> return body
                    2 -> throw IOException("Discord cerró la conexión")
                    3 -> write(4, body)
                }
            }
            throw IOException("Sin respuesta")
        }

        /** Con límite de tiempo: una lectura directa se quedaría esperando para siempre si Discord se cuelga. */
        private fun bytes(n: Int): ByteArray {
            val end = System.nanoTime() + 5_000_000_000
            val out = ByteArray(n)
            var got = 0
            while (got < n) {
                val ready = input.available()
                if (ready > 0) {
                    val r = input.read(out, got, minOf(ready, n - got))
                    if (r < 0) throw IOException("Conexión cerrada")
                    got += r
                } else {
                    if (System.nanoTime() > end) throw IOException("Discord no responde")
                    Thread.sleep(20)
                }
            }
            return out
        }

        fun close() { runCatching { file.close() } }

        companion object {
            fun open(pipe: String): Connection? {
                for (i in 0..9) {
                    val file = try { RandomAccessFile("$pipe$i", "rw") } catch (_: IOException) { continue }
                    val c = Connection(file)
                    try {
                        c.write(0, buildJsonObject { put("v", 1); put("client_id", Discord.APP_ID) })
                        if (c.read()["evt"]?.jsonPrimitive?.contentOrNull == "READY") return c
                    } catch (_: IOException) {}
                    c.close()
                }
                return null
            }
        }
    }
}
