package com.aoimelody.platform

import org.jetbrains.skia.Paint
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.IRect
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.FilterMipmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import com.aoimelody.audio.JavaSoundEngine
import com.aoimelody.core.CatalogSong
import com.aoimelody.core.DiscordPresence
import com.aoimelody.core.Share
import com.aoimelody.core.ShareLink
import com.aoimelody.core.AoiFonts
import com.aoimelody.core.AudioEngine
import com.aoimelody.core.ImageSearchSource
import com.aoimelody.core.JpToken
import com.aoimelody.core.LyricsTranslation
import com.aoimelody.core.TranslationLimitException
import com.aoimelody.core.Lrc
import com.aoimelody.core.LyricsCandidate
import com.aoimelody.core.LyricsDoc
import com.aoimelody.core.LyricsSource
import com.aoimelody.core.MediaCommand
import com.aoimelody.core.PlatformServices
import com.aoimelody.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.skia.Data
import org.jetbrains.skia.Image
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import org.jetbrains.skia.svg.SVGDOM
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import java.nio.charset.Charset
import java.security.MessageDigest
import java.time.Duration
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Base64
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.Executors
import kotlinx.coroutines.asCoroutineDispatcher
import javax.swing.JFileChooser
import java.awt.datatransfer.StringSelection

private const val ART_CACHE_MAX_BYTES = 48L * 1024 * 1024

/** Ajusta [src] a [w]×[h] y la desenfoca. Trabaja a la escala en la que sigma vale 3 px: al ampliarla no se pierde nada. */
internal fun blurBitmap(src: ImageBitmap, w: Int, h: Int, sigma: Float, fit: Boolean): ImageBitmap {
    val k = (3f / sigma).coerceIn(1f / 24f, 1f)
    val tw = (w * k).toInt().coerceAtLeast(8)
    val th = (h * k).toInt().coerceAtLeast(8)
    val rx = tw.toFloat() / src.width
    val ry = th.toFloat() / src.height
    val ratio = if (fit) minOf(rx, ry) else maxOf(rx, ry)
    val dw = src.width * ratio
    val dh = src.height * ratio
    val scaled = Surface.makeRasterN32Premul(tw, th)
    val out = Surface.makeRasterN32Premul(tw, th)
    try {
        Image.makeFromBitmap(src.asSkiaBitmap()).use { img ->
            scaled.canvas.drawImageRect(
                img, Rect.makeWH(img.width.toFloat(), img.height.toFloat()), Rect.makeXYWH((tw - dw) / 2, (th - dh) / 2, dw, dh),
                FilterMipmap(FilterMode.LINEAR, MipmapMode.LINEAR), null, true,
            )
        }
        val blur = ImageFilter.makeBlur(sigma * k, sigma * k, FilterTileMode.CLAMP, null, IRect.makeWH(tw, th))
        scaled.makeImageSnapshot().use { small ->
            Paint().use { p -> p.imageFilter = blur; out.canvas.drawImage(small, 0f, 0f, p) }
        }
        blur.close()
        return out.makeImageSnapshot().use { it.toComposeImageBitmap() }
    } finally {
        scaled.close()
        out.close()
    }
}

class DesktopPlatform : PlatformServices {
    override val audio: AudioEngine = JavaSoundEngine()
    override val supportedExtensions = com.aoimelody.audio.Ffmpeg.javaSoundExtensions + com.aoimelody.audio.Ffmpeg.extraExtensions
    override val fonts: AoiFonts by lazy {
        AoiFonts(
            sans = FontFamily(
                Font(resource = "fonts/Oxygen-Light.ttf", weight = FontWeight.Light),
                Font(resource = "fonts/Oxygen-Regular.ttf", weight = FontWeight.Normal),
                Font(resource = "fonts/Oxygen-Bold.ttf", weight = FontWeight.SemiBold),
                Font(resource = "fonts/Oxygen-Bold.ttf", weight = FontWeight.Bold),
                Font(resource = "fonts/Oxygen-Bold.ttf", weight = FontWeight.ExtraBold),
                Font(resource = "fonts/Oxygen-Bold.ttf", weight = FontWeight.Black),
            ),
            jp = FontFamily(
                Font(resource = "fonts/KaiseiDecol-Regular.ttf", weight = FontWeight.Normal),
                Font(resource = "fonts/KaiseiDecol-Medium.ttf", weight = FontWeight.Medium),
                Font(resource = "fonts/KaiseiDecol-Bold.ttf", weight = FontWeight.Bold),
                Font(resource = "fonts/KaiseiDecol-Bold.ttf", weight = FontWeight.ExtraBold),
                Font(resource = "fonts/KaiseiDecol-Bold.ttf", weight = FontWeight.Black),
            ),
            script = FontFamily(
                Font(resource = "fonts/DancingScript-Bold.ttf", weight = FontWeight.Bold),
            ),
            glyph = FontFamily(
                Font(resource = "fonts/Stick-Regular.ttf", weight = FontWeight.Normal),
            ),
        )
    }

    val dataDir: File = File(System.getenv("APPDATA") ?: System.getProperty("user.home"), "AoiMelody").apply { mkdirs() }
    override val downloader: com.aoimelody.core.DownloaderService = YtDlpDownloader(dataDir)
    private val artDir = File(dataDir, "art").apply { mkdirs() }
    private val lyricsCacheDir = File(dataDir, "lyrics").apply { mkdirs() }
    private val metadata = MetadataReader(artDir)
    private val httpClient: HttpClient by lazy {
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build()
    }

    /** Portadas decodificadas; sale primero la usada hace más tiempo. Limitada por memoria, no por número. */
    private val artCache = LinkedHashMap<String, ImageBitmap>(256, 0.75f, true)
    private var artCacheBytes = 0L
    private var artEvictedBytes = 0L

    private fun bytesOf(b: ImageBitmap) = b.width.toLong() * b.height * 4

    private fun cacheArtwork(key: String, bmp: ImageBitmap) {
        // Los píxeles viven fuera de Java: el recolector no nota su peso y hay que pedirle que los suelte
        if (putArtwork(key, bmp)) System.gc()
    }

    /** Guarda la portada; verdadero si ya se han descartado bastantes como para limpiar. */
    private fun putArtwork(key: String, bmp: ImageBitmap): Boolean = synchronized(artCache) {
        artCache.put(key, bmp)?.let { artCacheBytes -= bytesOf(it) }
        artCacheBytes += bytesOf(bmp)
        val it = artCache.entries.iterator()
        while (artCacheBytes > ART_CACHE_MAX_BYTES && artCache.size > 1 && it.hasNext()) {
            val size = bytesOf(it.next().value)
            it.remove()
            artCacheBytes -= size
            artEvictedBytes += size
        }
        (artEvictedBytes > ART_CACHE_MAX_BYTES).also { full -> if (full) artEvictedBytes = 0 }
    }

    override val lowEndDevice = Runtime.getRuntime().availableProcessors() <= 2

    /**
     * Pocas imágenes a la vez y con prioridad baja: al abrir Álbumes se pedían decenas de golpe y dejaban sin
     * procesador a la interfaz.
     */
    private val artDispatcher = Executors.newFixedThreadPool((Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4)) { r ->
        Thread(r, "caratulas").apply { isDaemon = true; priority = Thread.MIN_PRIORITY + 2 }
    }.asCoroutineDispatcher()
    private val thumbs = ArtThumbs(File(dataDir, "thumbs"))

    override fun trimMemory() {
        synchronized(artCache) { artCache.clear(); artCacheBytes = 0 }
        releaseUnusedMemory()
    }

    /** Recoge la basura y devuelve a Windows las páginas que no se están usando. */
    fun releaseUnusedMemory() {
        System.gc()
        sendToBridge("TRIM")
    }

    override fun setGamingKeys(on: Boolean) = sendToBridge(if (on) "KEYS:1" else "KEYS:0")
    override fun setLowPriority(low: Boolean) = sendToBridge(if (low) "LOW:1" else "LOW:0")

    override fun freezeImage(img: ImageBitmap): ImageBitmap = img.also { it.asSkiaBitmap().setImmutable() }

    override suspend fun blurImage(src: ImageBitmap, w: Int, h: Int, sigma: Float, fit: Boolean): ImageBitmap =
        withContext(Dispatchers.Default) { blurBitmap(src, w, h, sigma, fit) }

    // ─────────── Biblioteca ───────────

    override suspend fun scanLibrary(
        folders: List<String>,
        known: Map<String, Track>,
        onProgress: (Int, Int, String) -> Unit,
    ): List<Track> = withContext(Dispatchers.IO) {
        val files = folders.flatMap { root -> listAudio(File(root)) }.distinctBy { it.absolutePath.lowercase() }
        val total = files.size
        onProgress(0, total, "")
        val done = AtomicInteger(0)
        val now = System.currentTimeMillis()
        val sem = Semaphore(6)
        coroutineScope {
            files.map { f ->
                async {
                    sem.withPermit {
                        val k = known[f.absolutePath]
                        val t = if (k != null && k.lastModified == f.lastModified() && k.fileSize == f.length()) k
                        else runCatching { metadata.read(f, now).copy(addedAt = k?.addedAt ?: now) }.getOrNull()
                        val d = done.incrementAndGet()
                        if (d % 8 == 0 || d == total) onProgress(d, total, f.name)
                        t
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }

    private fun listAudio(root: File): List<File> {
        if (!root.exists()) return emptyList()
        if (root.isFile) return if (root.extension.lowercase() in supportedExtensions) listOf(root) else emptyList()
        return root.walkTopDown()
            .onEnter { d -> !d.name.startsWith("$") && !d.name.startsWith(".") }
            .filter { it.isFile && it.extension.lowercase() in supportedExtensions }
            .toList()
    }

    override suspend fun readPaths(paths: List<String>): List<Track> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        paths.flatMap { listAudio(File(it)) }.mapNotNull { runCatching { metadata.read(it, now) }.getOrNull() }
    }

    override fun isDirectory(path: String) = File(path).isDirectory

    // ─────────── Almacenamiento ───────────

    override fun readStore(name: String): String? = File(dataDir, name).takeIf { it.exists() }?.readText(Charsets.UTF_8)

    override fun writeStore(name: String, content: String) {
        runCatching {
            val target = File(dataDir, name)
            val tmp = File(dataDir, "$name.tmp")
            tmp.writeText(content, Charsets.UTF_8)
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        }
    }

    // ─────────── Imágenes ───────────

    override fun cachedArtwork(path: String, maxSize: Int): ImageBitmap? = synchronized(artCache) { artCache["$maxSize|$path"] }

    override suspend fun loadArtwork(path: String, maxSize: Int): ImageBitmap? {
        cachedArtwork(path, maxSize)?.let { return it }
        return withContext(artDispatcher) {
            runCatching {
                val file = File(path)
                val thumb = thumbs.read(file, maxSize)
                val img = Image.makeFromEncoded(thumb ?: file.readBytes())
                val opaque = img.imageInfo.isOpaque
                val scaled = if (img.width > maxSize || img.height > maxSize) {
                    val ratio = maxSize.toFloat() / maxOf(img.width, img.height)
                    val w = (img.width * ratio).toInt().coerceAtLeast(1)
                    val h = (img.height * ratio).toInt().coerceAtLeast(1)
                    val surface = Surface.makeRasterN32Premul(w, h)
                    surface.canvas.drawImageRect(img, Rect.makeWH(w.toFloat(), h.toFloat()))
                    surface.makeImageSnapshot().also { surface.close(); img.close() }
                } else img
                if (thumb == null && scaled !== img) thumbs.write(file, maxSize, scaled, opaque)
                val bmp = scaled.toComposeImageBitmap()
                scaled.close()
                cacheArtwork("$maxSize|$path", bmp)
                bmp
            }.getOrNull()
        }
    }

    // ─────────── Letras ───────────

    override suspend fun readLyrics(track: Track): LyricsDoc? = withContext(Dispatchers.IO) {
        userLyricsFile(track).takeIf { it.exists() }?.let { val t = readTextSmart(it); return@withContext LyricsDoc(t, LyricsSource.USER, Lrc.providerTag(t)) }
        val f = File(track.path)
        val dir = f.parentFile
        val base = f.nameWithoutExtension
        // 1) .lrc local con el mismo nombre que la canción
        val candidates = listOf(File(dir, "$base.lrc"), File(dir, "$base.LRC"), File(File(dir, "lyrics"), "$base.lrc"), File(dir, "$base.txt"))
        candidates.firstOrNull { it.exists() }?.let { return@withContext LyricsDoc(readTextSmart(it), LyricsSource.LOCAL) }
        metadata.readEmbeddedLyrics(f)?.let { return@withContext LyricsDoc(it, LyricsSource.EMBEDDED) }
        // 3) Lo que ya se descargó antes
        cachedLyricsFile(track).takeIf { it.exists() }?.let { val t = readTextSmart(it); LyricsDoc(t, LyricsSource.CACHE, Lrc.providerTag(t)) }
    }

    private fun lyricsGet(url: String): Pair<Int, String> {
        val req = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(12))
            .header("User-Agent", "AoiMelody/1.0")
            .GET()
            .build()
        val resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(Charsets.UTF_8))
        return resp.statusCode() to resp.body()
    }

    private fun enc(v: String) = URLEncoder.encode(v, Charsets.UTF_8)

    private fun lrclibCandidate(obj: JsonObject): LyricsCandidate? {
        val text = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: obj["plainLyrics"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return null
        return LyricsCandidate(
            "LRCLIB",
            obj["trackName"]?.jsonPrimitive?.contentOrNull ?: "",
            obj["artistName"]?.jsonPrimitive?.contentOrNull ?: "",
            obj["albumName"]?.jsonPrimitive?.contentOrNull ?: "",
            obj["duration"]?.jsonPrimitive?.doubleOrNull?.toInt(),
            text,
        )
    }

    private fun lrclibSearch(query: String): List<LyricsCandidate> = runCatching {
        val (code, body) = lyricsGet("https://lrclib.net/api/search?$query")
        if (code != 200) emptyList()
        else Json.parseToJsonElement(body).jsonArray.mapNotNull { runCatching { lrclibCandidate(it.jsonObject) }.getOrNull() }
    }.getOrDefault(emptyList())

    /** lyrics.ovh: solo letra sin sincronizar, pero cubre canciones que LRCLIB no tiene. */
    private fun lyricsOvh(title: String, artist: String): LyricsCandidate? = runCatching {
        if (artist.isBlank() || title.isBlank()) return null
        fun path(v: String) = enc(v).replace("+", "%20")
        val (code, body) = lyricsGet("https://api.lyrics.ovh/v1/${path(artist)}/${path(title)}")
        if (code != 200) return null
        val text = Json.parseToJsonElement(body).jsonObject["lyrics"]?.jsonPrimitive?.contentOrNull
            ?.replace("\r\n", "\n")?.trim()?.takeIf { it.isNotBlank() } ?: return null
        LyricsCandidate("lyrics.ovh", title, artist, "", null, text)
    }.getOrNull()

    override suspend fun searchLyrics(title: String, artist: String, album: String, durationMs: Long): List<LyricsCandidate> = withContext(Dispatchers.IO) {
        val t = title.trim()
        val a = artist.trim()
        if (t.isBlank()) return@withContext emptyList()
        val out = ArrayList<LyricsCandidate>()
        out += lrclibSearch(if (a.isNotBlank()) "track_name=${enc(t)}&artist_name=${enc(a)}" else "q=${enc(t)}")
        // Si la búsqueda estricta da poco, se amplía con una consulta libre
        if (out.size < 3) out += lrclibSearch("q=${enc("$a $t".trim())}")
        lyricsOvh(t, a)?.let { out += it }
        val dur = (durationMs / 1000).toInt().takeIf { it > 0 }
        out.distinctBy { it.provider + "|" + it.text.hashCode() }
            .sortedWith(
                compareByDescending<LyricsCandidate> { it.synced }
                    .thenBy { c -> if (dur != null && c.durationSec != null) kotlin.math.abs(c.durationSec - dur) else 9999 },
            )
    }

    override suspend fun fetchOnlineLyrics(track: Track): LyricsDoc? = withContext(Dispatchers.IO) {
        val title = track.title.trim()
        if (title.isBlank()) return@withContext null
        val artist = track.artist.trim()
        val album = track.album.trim()
        val durSec = (track.durationMs / 1000L).takeIf { it > 0 }
        fun keep(c: LyricsCandidate): LyricsDoc {
            cachedLyricsFile(track).writeText(Lrc.withProviderTag(c.text, c.provider), Charsets.UTF_8)
            return LyricsDoc(c.text, LyricsSource.WEB, c.provider)
        }
        // 1) LRCLIB: coincidencia directa por artista + canción (+ álbum y duración)
        if (artist.isNotBlank()) {
            val params = buildString {
                append("track_name=").append(enc(title))
                append("&artist_name=").append(enc(artist))
                if (album.isNotBlank()) append("&album_name=").append(enc(album))
                if (durSec != null) append("&duration=").append(durSec)
            }
            runCatching {
                val (code, body) = lyricsGet("https://lrclib.net/api/get?$params")
                if (code == 200) lrclibCandidate(Json.parseToJsonElement(body).jsonObject) else null
            }.getOrNull()?.let { return@withContext keep(it) }
        }
        // 2) LRCLIB: búsqueda flexible, sincronizada y con duración parecida primero
        val found = lrclibSearch(if (artist.isNotBlank()) "track_name=${enc(title)}&artist_name=${enc(artist)}" else "q=${enc(title)}")
        found.sortedWith(
            compareByDescending<LyricsCandidate> { it.synced }
                .thenBy { c -> if (durSec != null && c.durationSec != null) kotlin.math.abs(c.durationSec - durSec) else 9999L },
        ).firstOrNull()?.let { return@withContext keep(it) }
        // 3) Otra API si LRCLIB no la tiene
        lyricsOvh(title, artist)?.let { return@withContext keep(it) }
        null
    }

    override suspend fun saveUserLyrics(track: Track, text: String?, provider: String?) = withContext(Dispatchers.IO) {
        val f = userLyricsFile(track)
        if (text == null) { f.delete(); return@withContext }
        f.writeText(Lrc.withProviderTag(text, provider), Charsets.UTF_8)
    }

    override fun pickLyricsFile(): String? {
        val d = FileDialog(null as Frame?, "Cargar letra", FileDialog.LOAD)
        d.file = "*.lrc;*.txt"
        d.isVisible = true
        val dir = d.directory ?: return null
        val name = d.file ?: return null
        return File(dir, name).absolutePath
    }

    override suspend fun readTextFile(path: String): String? = withContext(Dispatchers.IO) {
        runCatching { File(path).takeIf { it.isFile && it.length() < 2_000_000 }?.let { readTextSmart(it) } }.getOrNull()
    }

    // ─────────── Romaji y traducción ───────────

    // El diccionario ocupa decenas de MB: se suelta si falta memoria y se vuelve a cargar al pedirlo
    private var jpTokenizerRef: java.lang.ref.SoftReference<com.atilika.kuromoji.ipadic.Tokenizer>? = null
    private val jpTokenizer: com.atilika.kuromoji.ipadic.Tokenizer
        @Synchronized get() = jpTokenizerRef?.get()
            ?: com.atilika.kuromoji.ipadic.Tokenizer().also { jpTokenizerRef = java.lang.ref.SoftReference(it) }

    override fun tokenizeJapanese(text: String): List<JpToken>? = runCatching {
        jpTokenizer.tokenize(text).map { t ->
            JpToken(t.surface, t.reading?.takeIf { it != "*" && it.isNotBlank() }, t.partOfSpeechLevel1 ?: "", t.partOfSpeechLevel2 ?: "")
        }
    }.getOrNull()

    override suspend fun translateLines(lines: List<String>, lang: String): LyricsTranslation = withContext(Dispatchers.IO) {
        val key = MessageDigest.getInstance("SHA-1").digest((lang + "\u0000" + lines.joinToString("\n")).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val cache = File(lyricsCacheDir, "$key.tr.txt")
        if (cache.exists()) {
            val all = cache.readText(Charsets.UTF_8).split("\n")
            val head = all.firstOrNull()?.removePrefix("#").orEmpty().split("|")
            val body = all.drop(1)
            if (body.size == lines.size) return@withContext LyricsTranslation(body, head[0].ifBlank { null }, head.getOrNull(1) ?: "Google Translate")
        }
        // Solo se envían las líneas con texto; se traducen en bloques y se vuelven a colocar en su sitio.
        // Primero Google Translate; si no responde o limita las peticiones, MyMemory.
        val idx = lines.indices.filter { lines[it].isNotBlank() }
        val google = runCatching { translateChunks(lines, idx, maxBytes = 4000) { googleTranslate(it, lang) } to "Google Translate" }
        val (done, provider) = google.getOrElse { first ->
            System.err.println("[AoiMelody] Google Translate falló: ${first.message}")
            translateChunks(lines, idx, maxBytes = 480) { myMemoryTranslate(it, lang) } to "MyMemory"
        }
        val (result, source) = done
        runCatching { cache.writeText("#" + (source ?: "") + "|" + provider + "\n" + result.joinToString("\n"), Charsets.UTF_8) }
        LyricsTranslation(result, source, provider)
    }

    /** Agrupa las líneas con texto en bloques de como mucho [maxBytes] (UTF-8) y las traduce con [translate]. */
    private fun translateChunks(
        lines: List<String>,
        idx: List<Int>,
        maxBytes: Int,
        translate: (List<String>) -> Pair<List<String>, String?>,
    ): Pair<List<String>, String?> {
        val out = Array(lines.size) { "" }
        var source: String? = null
        var start = 0
        while (start < idx.size) {
            var end = start
            var bytes = 0
            while (end < idx.size) {
                val n = lines[idx[end]].trim().toByteArray(Charsets.UTF_8).size + 1
                if (end > start && bytes + n > maxBytes) break
                bytes += n; end++
            }
            val chunk = idx.subList(start, end)
            val (translated, src) = translate(chunk.map { lines[it].trim() })
            if (source == null) source = src
            chunk.forEachIndexed { k, i -> out[i] = translated.getOrElse(k) { "" } }
            start = end
        }
        return out.toList() to source
    }

    /** Traduce varias líneas en una petición; si el número de líneas no cuadra, las traduce una a una. */
    private fun googleTranslate(lines: List<String>, lang: String): Pair<List<String>, String?> {
        fun call(text: String): Pair<String, String?> {
            val req = HttpRequest.newBuilder(URI.create("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=${enc(lang)}&dt=t"))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", "AoiMelody/1.0")
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString("q=" + enc(text)))
                .build()
            val resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(Charsets.UTF_8))
            if (resp.statusCode() != 200) error("Google Translate respondió ${resp.statusCode()}")
            val root = Json.parseToJsonElement(resp.body()).jsonArray
            val segs = root[0].jsonArray
            val sb = StringBuilder()
            for (seg in segs) seg.jsonArray.getOrNull(0)?.jsonPrimitive?.contentOrNull?.let { sb.append(it) }
            val src = root.getOrNull(2)?.jsonPrimitive?.contentOrNull
            return sb.toString() to src
        }
        val (joined, src) = call(lines.joinToString("\n"))
        val split = joined.split("\n").map { it.trim() }
        if (split.size == lines.size) return split to src
        return lines.map { call(it).first.trim() } to src
    }

    /** API pública de MyMemory (sin clave, hasta 500 bytes por petición y un cupo diario por equipo). */
    private fun myMemoryTranslate(lines: List<String>, lang: String): Pair<List<String>, String?> {
        fun call(text: String): Pair<String, String?> {
            val url = "https://api.mymemory.translated.net/get?q=${enc(text)}&langpair=${enc("autodetect|$lang")}"
            val resp = httpClient.send(
                HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15)).header("User-Agent", "AoiMelody/1.0").GET().build(),
                HttpResponse.BodyHandlers.ofString(Charsets.UTF_8),
            )
            val obj = runCatching { Json.parseToJsonElement(resp.body()).jsonObject }.getOrNull()
            val status = obj?.get("responseStatus")?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: resp.statusCode()
            if (status == 429) throw TranslationLimitException()
            if (status != 200 || obj == null) error("MyMemory respondió $status")
            val data = obj["responseData"]!!.jsonObject
            val text2 = data["translatedText"]?.jsonPrimitive?.contentOrNull ?: error("MyMemory sin texto")
            if (text2.startsWith("MYMEMORY WARNING")) throw TranslationLimitException()
            return text2 to data["detectedLanguage"]?.jsonPrimitive?.contentOrNull
        }
        val (joined, src) = call(lines.joinToString("\n"))
        val split = joined.split("\n").map { it.trim() }
        if (split.size == lines.size) return split to src
        return lines.map { call(it).first.trim() } to src
    }

    private fun lyricsKey(track: Track): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(track.id.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun cachedLyricsFile(track: Track) = File(lyricsCacheDir, "${lyricsKey(track)}.lrc")
    private fun userLyricsFile(track: Track) = File(lyricsCacheDir, "${lyricsKey(track)}.user.lrc")

    private fun readTextSmart(f: File): String {
        val bytes = f.readBytes()
        val utf8 = String(bytes, Charsets.UTF_8)
        if (!utf8.contains('�')) return utf8.removePrefix("﻿")
        return runCatching { String(bytes, Charset.forName("Shift_JIS")) }.getOrDefault(utf8)
    }

    // ─────────── Diálogos ───────────

    override fun pickFolder(): String? {
        val chooser = JFileChooser().apply {
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            dialogTitle = "Elige una carpeta de música"
            isAcceptAllFileFilterUsed = false
            currentDirectory = File(System.getProperty("user.home"), "Music").takeIf { it.exists() } ?: File(System.getProperty("user.home"))
        }
        return if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) chooser.selectedFile?.absolutePath else null
    }

    override fun pickAudioFiles(): List<String> {
        val d = FileDialog(null as Frame?, "Abrir archivos de audio", FileDialog.LOAD)
        d.isMultipleMode = true
        d.file = supportedExtensions.joinToString(";") { "*.$it" }
        d.isVisible = true
        return d.files?.map { it.absolutePath } ?: emptyList()
    }

    override fun pickImageFile(): String? {
        return pickImage("Elegir imagen de fondo")
    }

    override fun pickArtworkFile(): String? = pickImage("Elegir portada")

    // ───────────── Mascotas ─────────────
    private val BUNDLED_PETS = listOf("neiro", "kohaku")
    private val petImporter by lazy { PetImporter(File(dataDir, "pets")) }
    private val petSheets = java.util.concurrent.ConcurrentHashMap<String, ImageBitmap>()

    override fun listPets(): List<com.aoimelody.core.InstalledPet> = petImporter.list()

    override suspend fun importPet(path: String): com.aoimelody.core.PetImportResult =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            petImporter.import(path).also { r -> r.pet?.let { pet -> petSheets.keys.removeIf { it.startsWith(pet.dir) } } }
        }

    override fun deletePet(id: String) {
        petSheets.keys.removeIf { it.contains(File.separator + "pets" + File.separator + id) || it.contains("/pets/$id") }
        petImporter.delete(id)
    }

    override suspend fun installBundledPets(skip: Set<String>): List<com.aoimelody.core.InstalledPet> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            BUNDLED_PETS.filter { it !in skip }.mapNotNull { id -> installBundledPet(id) }
        }

    /** Se copia desde los recursos a una carpeta temporal y pasa por el mismo validador que las mascotas subidas. */
    private fun installBundledPet(id: String): com.aoimelody.core.InstalledPet? {
        val tmp = java.nio.file.Files.createTempDirectory("aoi-pet").toFile()
        return try {
            fun copy(name: String): Boolean {
                val res = javaClass.getResourceAsStream("/pets/$id/$name") ?: return false
                res.use { input -> File(tmp, name).outputStream().use { input.copyTo(it) } }
                return true
            }
            if (!copy("mascota.json")) return null
            val pack = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                .decodeFromString<com.aoimelody.core.PetPack>(File(tmp, "mascota.json").readText())
            if (!pack.stages.all { copy(it.sheet) }) return null
            petImporter.import(tmp.absolutePath).pet
        } catch (e: Throwable) {
            System.err.println("No se pudo instalar la mascota incluida $id: $e")
            null
        } finally {
            tmp.deleteRecursively()
        }
    }

    override fun pickPetSource(): String? {
        val d = FileDialog(null as Frame?, "Elegir mascota (mascota.json o imagen animada)", FileDialog.LOAD)
        d.file = "mascota.json;*.json;*.gif;*.webp;*.png;*.apng"
        d.isVisible = true
        val dir = d.directory ?: return null
        val name = d.file ?: return null
        return File(dir, name).absolutePath
    }

    private val accessoryImporter by lazy { AccessoryImporter(File(dataDir, "accessories")) }

    override fun listAccessories(): List<com.aoimelody.core.InstalledAccessory> = accessoryImporter.list()

    override suspend fun importAccessory(path: String): com.aoimelody.core.AccessoryImportResult =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            accessoryImporter.import(path).also { r -> r.accessory?.let { a -> petSheets.remove(a.imagePath) } }
        }

    override fun deleteAccessory(id: String) {
        petSheets.keys.removeIf { it.contains("accessories") && it.contains(id) }
        accessoryImporter.delete(id)
    }

    override fun pickAccessorySource(): String? {
        val d = FileDialog(null as Frame?, "Elegir accesorio (accesorio.json o imagen PNG)", FileDialog.LOAD)
        d.file = "accesorio.json;*.json;*.png;*.webp;*.gif"
        d.isVisible = true
        val dir = d.directory ?: return null
        val name = d.file ?: return null
        return File(dir, name).absolutePath
    }

    override fun petSheet(path: String): ImageBitmap? = petSheets[path] ?: runCatching {
        org.jetbrains.skia.Image.makeFromEncoded(File(path).readBytes()).toComposeImageBitmap()
    }.getOrNull()?.also { petSheets[path] = it }

    private val pixelArtCache = java.util.concurrent.ConcurrentHashMap<String, java.util.Optional<ImageBitmap>>()
    private val pixelArtDir = File(dataDir, "pixelart")

    override fun pixelArt(key: String): ImageBitmap? = pixelArtCache.getOrPut(key) {
        val safe = key.replace(Regex("[^a-zA-Z0-9_/-]"), "_")
        val bytes = javaClass.getResourceAsStream("/pixelart/$safe.png")?.use { it.readBytes() }
            ?: File(pixelArtDir, "$safe.png").takeIf { it.isFile }?.readBytes()
        java.util.Optional.ofNullable(bytes?.let { b ->
            runCatching { org.jetbrains.skia.Image.makeFromEncoded(b).toComposeImageBitmap() }.getOrNull()
        })
    }.orElse(null)

    private fun pickImage(title: String): String? {
        val d = FileDialog(null as Frame?, title, FileDialog.LOAD)
        d.file = "*.png;*.jpg;*.jpeg;*.webp;*.bmp"
        d.isVisible = true
        val dir = d.directory ?: return null
        val name = d.file ?: return null
        return File(dir, name).absolutePath
    }

    override suspend fun writeTrackMetadata(track: Track): Track =
        withContext(Dispatchers.IO) { metadata.write(track) }

    override suspend fun deleteTrack(path: String) {
        withContext(Dispatchers.IO) { Files.delete(File(path).toPath()) }
    }

    override suspend fun downloadArtwork(url: String): String = withContext(Dispatchers.IO) {
        val bytes: ByteArray
        val contentType: String
        if (url.startsWith("data:image/")) {
            val header = url.substringBefore(',')
            require(header.endsWith(";base64")) { "La imagen debe estar codificada en base64" }
            contentType = header.substringAfter("data:").substringBefore(';').lowercase()
            bytes = Base64.getDecoder().decode(url.substringAfter(',', ""))
        } else {
            val uri = URI.create(url)
            require(uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) { "La dirección de la imagen no es válida" }
            val request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", "AoiMelody/1.0")
                .GET()
                .build()
            val response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray())
            require(response.statusCode() in 200..299) { "El sitio respondió con HTTP ${response.statusCode()}" }
            contentType = response.headers().firstValue("Content-Type").orElse("").substringBefore(';').lowercase()
            require(contentType.startsWith("image/")) { "La dirección no contiene una imagen" }
            bytes = response.body()
        }
        require(bytes.isNotEmpty() && bytes.size <= 20 * 1024 * 1024) { "La imagen está vacía o supera 20 MB" }
        require(contentType in setOf("image/jpeg", "image/png", "image/webp", "image/gif", "image/bmp")) {
            "Formato de imagen no compatible: $contentType"
        }
        val decoded = Image.makeFromEncoded(bytes)
        try {
            require(decoded.width > 0 && decoded.height > 0) { "No se pudo leer la imagen" }
        } finally {
            decoded.close()
        }
        val extension = when (contentType) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> "bmp"
        }
        File(artDir, "cover-${UUID.randomUUID()}.$extension").apply { writeBytes(bytes) }.absolutePath
    }

    override fun openImageSearch(
        track: Track,
        source: ImageSearchSource,
        onImageSelected: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        DesktopArtworkSearchWindow.open(track, source, onImageSelected, onError)
    }

    override fun readClipboardText(): String? {
        val clipboard = Toolkit.getDefaultToolkit().systemClipboard
        if (!clipboard.isDataFlavorAvailable(DataFlavor.stringFlavor)) return null
        return clipboard.getData(DataFlavor.stringFlavor) as? String
    }

    override suspend fun songLink(track: Track): ShareLink? = withContext(Dispatchers.IO) {
        metadata.readComment(File(track.path))?.let(Share::fromComment)?.let { return@withContext it }
        // Archivos de otro origen: se busca en el catálogo de iTunes, que no pide cuenta ni clave
        listOf("US", "JP").firstNotNullOfOrNull { country ->
            runCatching {
                val (code, body) = lyricsGet("https://itunes.apple.com/search?entity=song&limit=10&country=$country&term=${enc(Share.query(track))}")
                if (code != 200) return@runCatching null
                val found = Json.parseToJsonElement(body).jsonObject["results"]!!.jsonArray.mapNotNull { r ->
                    val o = r.jsonObject
                    fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull
                    CatalogSong(s("trackId")?.toLongOrNull() ?: return@mapNotNull null, s("trackName") ?: "", s("artistName") ?: "", s("trackTimeMillis")?.toLongOrNull() ?: 0, s("artworkUrl100")?.replace("100x100", "512x512"))
                }
                Share.match(track, found)
            }.getOrNull()
        }?.let(Share::fromCatalog)
    }

    override fun copyText(text: String) {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }

    override fun copyImage(png: ByteArray) {
        val src = javax.imageio.ImageIO.read(png.inputStream())
        // Sin canal alfa: con él, muchas apps de Windows pegan la imagen con los colores cambiados
        val img = java.awt.image.BufferedImage(src.width, src.height, java.awt.image.BufferedImage.TYPE_INT_RGB)
        img.createGraphics().apply { drawImage(src, 0, 0, null); dispose() }
        val content = object : java.awt.datatransfer.Transferable {
            override fun getTransferDataFlavors() = arrayOf(DataFlavor.imageFlavor)
            override fun isDataFlavorSupported(f: DataFlavor) = f == DataFlavor.imageFlavor
            override fun getTransferData(f: DataFlavor): Any = if (isDataFlavorSupported(f)) img else throw java.awt.datatransfer.UnsupportedFlavorException(f)
        }
        Toolkit.getDefaultToolkit().systemClipboard.setContents(content, null)
    }

    override fun saveImage(suggestedName: String, png: ByteArray): Boolean {
        val d = FileDialog(null as Frame?, "Guardar imagen", FileDialog.SAVE)
        d.file = suggestedName.replace(Regex("""[\\/:*?"<>|]"""), "_")
        d.isVisible = true
        val dir = d.directory ?: return false
        val name = d.file ?: return false
        File(dir, if (name.endsWith(".png", ignoreCase = true)) name else "$name.png").writeBytes(png)
        return true
    }

    override fun renderImage(width: Dp, height: Dp, scale: Float, content: @Composable () -> Unit): ByteArray {
        val scene = androidx.compose.ui.ImageComposeScene(
            (width.value * scale).toInt(), (height.value * scale).toInt(), androidx.compose.ui.unit.Density(scale), content = content,
        )
        try {
            return requireNotNull(scene.render().encodeToData()) { "No se pudo crear la imagen" }.bytes
        } finally {
            scene.close()
        }
    }

    override fun qrCode(text: String): List<BooleanArray>? = runCatching {
        val m = com.google.zxing.qrcode.encoder.Encoder.encode(text, com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.L).matrix
        List(m.height) { y -> BooleanArray(m.width) { x -> m.get(x, y).toInt() == 1 } }
    }.getOrNull()

    override val systemName: String get() = System.getProperty("os.name")

    override fun openLink(url: String) = Desktop.getDesktop().browse(URI.create(url))

    override fun searchYouTube(track: Track) {
        val query = URLEncoder.encode("${track.title} ${track.artistName}", Charsets.UTF_8)
        Desktop.getDesktop().browse(URI.create("https://www.youtube.com/results?search_query=$query"))
    }

    override fun saveTextFile(suggestedName: String, content: String): Boolean {
        val d = FileDialog(null as Frame?, "Guardar", FileDialog.SAVE)
        d.file = suggestedName.replace(Regex("""[\\/:*?"<>|]"""), "_")
        d.isVisible = true
        val dir = d.directory ?: return false
        val name = d.file ?: return false
        return runCatching { File(dir, name).writeText(content, Charsets.UTF_8); true }.getOrDefault(false)
    }

    override fun importM3u(): Pair<String, List<String>>? {
        val d = FileDialog(null as Frame?, "Importar playlist M3U", FileDialog.LOAD)
        d.file = "*.m3u;*.m3u8"
        d.isVisible = true
        val dir = d.directory ?: return null
        val name = d.file ?: return null
        val f = File(dir, name)
        val text = if (f.extension.lowercase() == "m3u8") f.readText(Charsets.UTF_8) else readTextSmart(f)
        val paths = text.lineSequence().map { it.trim().removePrefix("﻿") }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { p -> File(p).let { if (it.isAbsolute) it else File(f.parentFile, p) }.absoluteFile.normalize() }
            .filter { it.exists() }
            .map { it.absolutePath }
            .toList()
        return f.nameWithoutExtension to paths
    }

    override fun revealInExplorer(path: String) {
        runCatching { ProcessBuilder("explorer.exe", "/select,", path).start() }
    }

    // ─────────── Controles multimedia del sistema (SMTC + teclas globales) ───────────

    private var mediaProcess: Process? = null
    private var mediaWriter: java.io.BufferedWriter? = null
    private var lastMediaTrackId: String? = null

    /** Copia el recurso [name] a la carpeta de datos, solo si cambió. */
    private fun extractNative(name: String): File? {
        val bytes = DesktopPlatform::class.java.getResourceAsStream("/native/$name")?.use { it.readBytes() } ?: return null
        val file = File(File(dataDir, "bin").apply { mkdirs() }, name)
        // Con otra copia de la app abierta el archivo está en uso: vale el que hay
        runCatching { if (!file.isFile || !file.readBytes().contentEquals(bytes)) file.writeBytes(bytes) }
        return file.takeIf { it.isFile }
    }

    /**
     * Puente nativo (tools/bridge): unos 5 MB y sin espera activa. Si Windows o un antivirus no lo dejan
     * arrancar, se usa el guion de PowerShell, que hace lo mismo salvo el modo juego pero ocupa unos 100 MB.
     */
    private fun launchBridge(): Process? {
        extractNative("aoi_bridge.exe")?.let { exe ->
            runCatching {
                val proc = ProcessBuilder(exe.absolutePath, ProcessHandle.current().pid().toString()).start()
                if (!proc.waitFor(400, java.util.concurrent.TimeUnit.MILLISECONDS)) return proc
            }
        }
        val script = extractNative("aoi_smtc.ps1") ?: return null
        return ProcessBuilder(
            "powershell.exe",
            "-NoProfile",
            "-ExecutionPolicy", "Bypass",
            "-WindowStyle", "Hidden",
            "-File", script.absolutePath,
        ).start()
    }

    @Synchronized
    private fun sendToBridge(line: String) {
        runCatching { mediaWriter?.apply { write(line); newLine(); flush() } }
    }

    override fun startMediaBridge(onFullscreenApp: (Int) -> Unit, onCommand: (MediaCommand) -> Unit) {
        if (mediaProcess != null) return
        runCatching {
            val proc = launchBridge() ?: return
            mediaProcess = proc
            mediaWriter = proc.outputStream.bufferedWriter(Charsets.UTF_8)
            Thread({
                runCatching {
                    proc.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.startsWith("game:")) { line.substring(5).trim().toIntOrNull()?.let(onFullscreenApp); continue }
                            val cmd = when (line.trim()) {
                                "play" -> MediaCommand.PLAY
                                "pause" -> MediaCommand.PAUSE
                                "toggle" -> MediaCommand.TOGGLE
                                "stop" -> MediaCommand.STOP
                                "next" -> MediaCommand.NEXT
                                "previous" -> MediaCommand.PREVIOUS
                                "volume+" -> MediaCommand.VOLUME_UP
                                "volume-" -> MediaCommand.VOLUME_DOWN
                                "bar" -> MediaCommand.GAMING_BAR
                                else -> null
                            }
                            if (cmd != null) onCommand(cmd)
                        }
                    }
                }
            }, "AoiMediaBridge-Reader").apply {
                isDaemon = true
                start()
            }
        }
    }

    @Synchronized
    override fun updateMediaSession(playing: Boolean, track: Track?) {
        val w = mediaWriter ?: return
        runCatching {
            if (track != null && track.id != lastMediaTrackId) {
                lastMediaTrackId = track.id
                fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')
                w.write("META:${clean(track.title)}\t${clean(track.artistName)}\t${clean(track.albumName)}\t${clean(track.artPath ?: "")}")
                w.newLine()
            }
            val status = when {
                track == null -> "Stopped"
                playing -> "Playing"
                else -> "Paused"
            }
            w.write("STATUS:$status")
            w.newLine()
            w.flush()
        }
    }

    private val discord = DiscordLink()
    override fun setDiscord(on: Boolean, presence: DiscordPresence?) = discord.set(on, presence)
    override val discordConnected: Boolean get() = discord.connected

    @Synchronized
    override fun stopMediaBridge() {
        discord.set(false, null)
        runCatching {
            mediaWriter?.apply {
                write("QUIT")
                newLine()
                flush()
                close()
            }
        }
        mediaWriter = null
        mediaProcess?.destroy()
        mediaProcess = null
    }
}
