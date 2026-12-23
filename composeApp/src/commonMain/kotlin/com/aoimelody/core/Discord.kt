package com.aoimelody.core

import com.aoimelody.model.Track
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** Lo que se ve en el perfil de Discord mientras suena una canción (Rich Presence). */
data class DiscordPresence(
    val title: String,
    val artist: String,
    val album: String,
    /** Momento (epoch ms) en que la canción habría empezado y terminará, a la velocidad actual. */
    val startMs: Long,
    val endMs: Long?,
    val coverUrl: String? = null,
    val songUrl: String? = null,
    val buttons: Boolean = true,
)

object Discord {
    /** Identificador público de la aplicación «AoiMelody» en Discord. No es una clave. */
    const val APP_ID = "1585370181868322939"
    const val DOWNLOAD_URL = "https://github.com/NamiDev-79/AoiMelody-Desktop/releases"

    fun presence(t: Track, positionMs: Long, durationMs: Long, rate: Float, now: Long, link: ShareLink?, buttons: Boolean): DiscordPresence {
        val start = now - (positionMs / rate).toLong()
        return DiscordPresence(
            Share.title(t), t.artist.trim(), t.album.trim(), start,
            if (durationMs > 0) start + (durationMs / rate).toLong() else null,
            link?.cover?.takeIf { it.length <= 256 }, link?.takeIf { it.exact && it.url.length <= 256 }?.url, buttons,
        )
    }

    /** Orden SET_ACTIVITY; con [p] null se borra del perfil. */
    fun command(p: DiscordPresence?, pid: Long, nonce: String): JsonObject = buildJsonObject {
        put("cmd", "SET_ACTIVITY")
        put("nonce", nonce)
        putJsonObject("args") {
            put("pid", pid)
            if (p == null) put("activity", JsonNull) else put("activity", activity(p))
        }
    }

    private fun activity(p: DiscordPresence) = buildJsonObject {
        put("type", 2) // «Escuchando»
        text(p.title)?.let { put("details", it) }
        text(p.artist)?.let { put("state", it) }
        putJsonObject("timestamps") {
            put("start", p.startMs)
            p.endMs?.let { put("end", it) }
        }
        // Sin portada, Discord enseña el icono de la aplicación
        if (p.coverUrl != null) putJsonObject("assets") {
            put("large_image", p.coverUrl)
            text(p.album)?.let { put("large_text", it) }
        }
        if (p.buttons) putJsonArray("buttons") {
            p.songUrl?.let { addJsonObject { put("label", "Escuchar esta canción"); put("url", it) } }
            addJsonObject { put("label", "Descargar AoiMelody"); put("url", DOWNLOAD_URL) }
        }
    }

    /** Discord rechaza la actividad entera si un texto no tiene entre 2 y 128 caracteres. */
    internal fun text(s: String): String? {
        val t = s.trim()
        return when {
            t.isEmpty() -> null
            t.length < 2 -> t + "\u200B"
            t.length <= 128 -> t
            else -> t.take(if (t[126].isHighSurrogate()) 126 else 127) + "…"
        }
    }
}
