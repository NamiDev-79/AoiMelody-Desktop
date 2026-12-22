package com.aoimelody.platform

import com.aoimelody.core.DownloadEvent
import com.aoimelody.core.DownloadRequest
import com.aoimelody.core.DownloaderService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.bytedeco.javacpp.Loader
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

/**
 * Envoltorio de yt-dlp para Windows.
 *  - El ejecutable vive en la carpeta raíz de la app (o en [dataDir] si esa carpeta no es escribible).
 *  - Las cookies las aporta el usuario y se guardan en [dataDir] (nunca junto al ejecutable ni en el repo).
 *  - FFmpeg sale del que ya empaqueta JavaCV, así no hace falta instalar nada más.
 */
class YtDlpDownloader(private val dataDir: File) : DownloaderService {

    private val http: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(15))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()

    private val cookiesFile = File(dataDir, "cookies.txt")
    private val running = ConcurrentHashMap.newKeySet<Process>()

    private fun appRoot(): File {
        val cmd = ProcessHandle.current().info().command().orElse(null)?.let(::File)
        // App empaquetada: la carpeta del .exe. En desarrollo (java.exe) se usa el directorio de trabajo.
        val dir = if (cmd != null && !cmd.nameWithoutExtension.lowercase().startsWith("java")) cmd.parentFile
        else File(System.getProperty("user.dir"))
        return if (dir != null && dir.isDirectory && dir.canWrite()) dir else dataDir
    }

    private fun toolFile() = File(appRoot(), "yt-dlp.exe")

    override fun isToolInstalled() = toolFile().isFile
    override fun toolLocation(): String = toolFile().absolutePath

    private val ffmpegDir: File? by lazy {
        runCatching {
            val ffmpeg = File(Loader.load(org.bytedeco.ffmpeg.ffmpeg::class.java))
            runCatching { Loader.load(org.bytedeco.ffmpeg.ffprobe::class.java) }
            ffmpeg.parentFile
        }.getOrNull()
    }

    // ─────────── Herramienta ───────────

    override suspend fun toolVersion(): String? = withContext(Dispatchers.IO) {
        if (!isToolInstalled()) return@withContext null
        runCatching { runSimple(listOf(toolFile().absolutePath, "--version"), 20).trim().lineSequence().firstOrNull() }.getOrNull()
    }

    override suspend fun installTool(onProgress: (Float) -> Unit): Result<String> = withContext(Dispatchers.IO) {
        val target = toolFile()
        val tmp = File(target.parentFile, "yt-dlp.exe.part")
        try {
            val base = "https://github.com/yt-dlp/yt-dlp/releases/latest/download"
            val resp = http.send(
                HttpRequest.newBuilder(URI.create("$base/yt-dlp.exe")).GET().build(),
                HttpResponse.BodyHandlers.ofInputStream(),
            )
            check(resp.statusCode() == 200) { "GitHub respondió ${resp.statusCode()}" }
            val total = resp.headers().firstValueAsLong("Content-Length").orElse(-1L)
            val digest = MessageDigest.getInstance("SHA-256")
            var read = 0L
            resp.body().use { input ->
                tmp.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        digest.update(buf, 0, n)
                        read += n
                        if (total > 0) onProgress((read.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
            // Verificación de integridad contra el SHA2-256SUMS oficial de la misma versión.
            val sums = http.send(
                HttpRequest.newBuilder(URI.create("$base/SHA2-256SUMS")).GET().build(),
                HttpResponse.BodyHandlers.ofString(),
            ).also { check(it.statusCode() == 200) { "No se pudo obtener SHA2-256SUMS (${it.statusCode()})" } }.body()
            val expected = sums.lineSequence()
                .map { it.trim().split(Regex("\\s+")) }
                .firstOrNull { it.size >= 2 && it[1].trimStart('*') == "yt-dlp.exe" }?.get(0)
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            check(expected != null && expected.equals(actual, ignoreCase = true)) { "La verificación SHA-256 falló; se descartó el archivo" }

            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            val version = runSimple(listOf(target.absolutePath, "--version"), 30).trim().lineSequence().first()
            Result.success(version)
        } catch (e: CancellationException) {
            tmp.delete(); throw e
        } catch (e: Exception) {
            tmp.delete()
            Result.failure(e)
        }
    }

    override suspend fun updateTool(): Result<String> = withContext(Dispatchers.IO) {
        try {
            check(isToolInstalled()) { "yt-dlp no está instalado" }
            runSimple(listOf(toolFile().absolutePath, "-U"), 120)
            Result.success(runSimple(listOf(toolFile().absolutePath, "--version"), 30).trim().lineSequence().first())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun runSimple(cmd: List<String>, timeoutSec: Long): String {
        val p = processBuilder(cmd).start()
        running += p
        try {
            val out = p.inputStream.bufferedReader(Charsets.UTF_8).readText()
            p.waitFor(timeoutSec, java.util.concurrent.TimeUnit.SECONDS)
            return out
        } finally {
            running -= p
            if (p.isAlive) killTree(p)
        }
    }

    // ─────────── Cookies ───────────

    override fun hasCookies() = cookiesFile.isFile && cookiesFile.length() > 0

    override fun importCookies(): Boolean? {
        val d = FileDialog(null as Frame?, "Elige tu archivo cookies.txt", FileDialog.LOAD)
        d.file = "*.txt"
        d.isVisible = true
        val dir = d.directory ?: return null
        val name = d.file ?: return null
        val src = File(dir, name)
        // Formato Netscape: líneas de 7 campos separados por tabulador.
        val valid = runCatching {
            src.length() < 5_000_000 && src.useLines(Charsets.UTF_8) { lines ->
                lines.any { !it.startsWith("#") && it.split('\t').size >= 7 }
            }
        }.getOrDefault(false)
        if (!valid) return false
        return runCatching {
            Files.copy(src.toPath(), cookiesFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            true
        }.getOrDefault(false)
    }

    override fun removeCookies() {
        cookiesFile.delete()
    }

    // ─────────── Descarga ───────────

    private fun processBuilder(cmd: List<String>): ProcessBuilder =
        ProcessBuilder(cmd).redirectErrorStream(true).also {
            it.environment()["PYTHONIOENCODING"] = "utf-8"
            it.environment()["PYTHONUTF8"] = "1"
        }

    private fun buildCommand(r: DownloadRequest): List<String> = buildList {
        add(toolFile().absolutePath)
        // Sin consola, yt-dlp escribe en la página de códigos de Windows (cp1252) y los acentos
        // llegan rotos («Ch�rie»), también en las rutas. Forzamos UTF-8.
        add("--encoding"); add("utf-8")
        add("--cookies"); add(cookiesFile.absolutePath)
        ffmpegDir?.let { add("--ffmpeg-location"); add(it.absolutePath) }
        add("-f"); add("bestaudio")
        add("-x")
        add("--audio-format"); add(r.format.ytdlp)
        if (r.format == com.aoimelody.core.DownloadFormat.MP3) { add("--audio-quality"); add("0") }
        if (r.format.embedsCover) { add("--embed-thumbnail"); add("--convert-thumbnails"); add("jpg") }
        add("--embed-metadata")
        add(if (r.playlist) "--yes-playlist" else "--no-playlist")
        add("--newline")
        add("--windows-filenames")
        add("-P"); add(r.folder)
        add("-o"); add("%(title)s.%(ext)s")
        add("--")            // lo siguiente es siempre una URL, nunca una opción
        add(r.url)
    }

    private val progressRe = Regex("""\[download]\s+([\d.]+)%(?:.*?\bat\s+(\S+))?(?:.*?\bETA\s+(\S+))?""")
    private val itemRe = Regex("""Downloading item (\d+) of (\d+)""")

    override suspend fun download(request: DownloadRequest, onEvent: (DownloadEvent) -> Unit): Result<List<String>> =
        withContext(Dispatchers.IO) {
            try {
                check(isToolInstalled()) { "yt-dlp no está instalado" }
                check(hasCookies()) { "Faltan las cookies" }
                File(request.folder).mkdirs()
                val outputs = LinkedHashSet<String>()
                var lastError: String? = null
                var index = 1
                var count = 1
                coroutineScope {
                    val proc = processBuilder(buildCommand(request)).start()
                    running += proc
                    // Si se cancela la corrutina, matamos yt-dlp y ffmpeg: eso desbloquea la lectura.
                    val watchdog = launch { try { awaitCancellation() } finally { killTree(proc) } }
                    try {
                        // ISO-8859-1 conserva los bytes tal cual; cada línea se decodifica después.
                        proc.inputStream.bufferedReader(Charsets.ISO_8859_1).forEachLine { rawBytes ->
                            val line = decodeLine(rawBytes).trim()
                            itemRe.find(line)?.let { index = it.groupValues[1].toInt(); count = it.groupValues[2].toInt() }
                            when {
                                line.startsWith("[download] Destination:") -> {
                                    val title = File(line.substringAfter("Destination:").trim()).nameWithoutExtension
                                    onEvent(DownloadEvent.Title(title, index, count))
                                }
                                line.startsWith("[ExtractAudio] Destination:") -> {
                                    outputs += line.substringAfter("Destination:").trim()
                                    onEvent(DownloadEvent.Processing)
                                }
                                line.startsWith("[ExtractAudio] Not converting audio") -> {
                                    Regex("""Not converting audio (.+?); file is already""").find(line)?.let { outputs += it.groupValues[1] }
                                    onEvent(DownloadEvent.Processing)
                                }
                                line.startsWith("[download]") && line.endsWith("has already been downloaded") -> {
                                    outputs += line.removePrefix("[download]").removeSuffix("has already been downloaded").trim()
                                }
                                line.startsWith("[download]") -> progressRe.find(line)?.let { m ->
                                    onEvent(DownloadEvent.Progress((m.groupValues[1].toFloatOrNull() ?: 0f) / 100f, m.groupValues[2], m.groupValues[3]))
                                }
                                line.startsWith("[Metadata]") || line.startsWith("[EmbedThumbnail]") ||
                                    line.startsWith("[ThumbnailsConvertor]") || line.startsWith("[Fixup") -> onEvent(DownloadEvent.Processing)
                                line.startsWith("ERROR:") -> lastError = line.removePrefix("ERROR:").trim()
                            }
                        }
                        ensureActive() // si nos cancelaron, que salga como cancelación y no como error
                        val code = proc.waitFor()
                        if (code != 0) error(friendly(lastError) ?: "yt-dlp terminó con código $code")
                    } finally {
                        watchdog.cancel()
                        running -= proc
                        if (proc.isAlive) killTree(proc)
                    }
                }
                outputs.forEach { onEvent(DownloadEvent.Output(it)) }
                Result.success(outputs.toList())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /** UTF-8 estricto; si la línea no es UTF-8 válido, se interpreta con la página de códigos del sistema. */
    private fun decodeLine(latin1: String): String {
        val bytes = latin1.toByteArray(Charsets.ISO_8859_1)
        return try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                .decode(java.nio.ByteBuffer.wrap(bytes)).toString()
        } catch (_: java.nio.charset.CharacterCodingException) {
            val fallback = runCatching { charset(System.getProperty("sun.jnu.encoding") ?: "windows-1252") }.getOrDefault(charset("windows-1252"))
            String(bytes, fallback)
        }
    }

    private fun friendly(msg: String?): String? = when {
        msg == null -> null
        msg.contains("Sign in to confirm", ignoreCase = true) || msg.contains("cookies", ignoreCase = true) ->
            "YouTube pidió iniciar sesión: revisa que tus cookies sigan vigentes. ($msg)"
        else -> msg
    }

    override fun cancelAll() {
        running.toList().forEach { killTree(it) }
    }

    private fun killTree(p: Process) {
        runCatching { p.descendants().forEach { it.destroyForcibly() } }
        runCatching { p.destroyForcibly() }
    }
}
