package com.aoimelody.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontFamily
import com.aoimelody.model.Track

enum class ImageSearchSource { GOOGLE, PINTEREST }

@Immutable
data class AoiFonts(
    val sans: FontFamily = FontFamily.Default,
    val jp: FontFamily = FontFamily.Default,
    val script: FontFamily = FontFamily.Default,
    val glyph: FontFamily = FontFamily.Default,
)

/** Motor de audio independiente de la plataforma. */
interface AudioEngine {
    var listener: AudioListener?
    fun load(path: String, startMs: Long = 0, autoPlay: Boolean = true)
    fun play()
    fun pause()
    fun stop()
    fun seekTo(ms: Long)
    fun positionMs(): Long
    fun setPlaybackRate(rate: Float)
    fun setVolume(volume: Float)
    fun setEqualizer(enabled: Boolean, gainsDb: FloatArray, preampDb: Float)
    /** Rellena [out] con magnitudes 0..1 en bandas logarítmicas. */
    fun spectrum(out: FloatArray)
    fun release()
}

interface AudioListener {
    fun onEnded()
    fun onError(message: String)
}

enum class MediaCommand { PLAY, PAUSE, TOGGLE, STOP, NEXT, PREVIOUS, VOLUME_UP, VOLUME_DOWN, GAMING_BAR }

/** Servicios que dependen del sistema operativo (archivos, diálogos, audio, imágenes). */
interface PlatformServices {
    val audio: AudioEngine
    /** Descargas de música con yt-dlp. */
    val downloader: DownloaderService
    val supportedExtensions: Set<String>
    /** Tipografías del sistema de diseño AoiMelody. */
    val fonts: AoiFonts get() = AoiFonts()

    suspend fun scanLibrary(
        folders: List<String>,
        known: Map<String, Track>,
        onProgress: (done: Int, total: Int, current: String) -> Unit,
    ): List<Track>

    /** Lee archivos sueltos o carpetas (arrastrar y soltar). */
    suspend fun readPaths(paths: List<String>): List<Track>

    fun isDirectory(path: String): Boolean
    fun readStore(name: String): String?
    fun writeStore(name: String, content: String)

    fun cachedArtwork(path: String, maxSize: Int): ImageBitmap?
    suspend fun loadArtwork(path: String, maxSize: Int): ImageBitmap?
    /** [src] ajustada a [w]×[h] y desenfocada, a la resolución mínima que no se nota. */
    suspend fun blurImage(src: ImageBitmap, w: Int, h: Int, sigma: Float, fit: Boolean): ImageBitmap
    /** Marca la imagen como definitiva: sin esto se copia y se vuelve a subir a la GPU en cada cuadro. */
    fun freezeImage(img: ImageBitmap): ImageBitmap = img
    /** Procesador de gama baja: en automático, la interfaz usa el modo fluido. */
    val lowEndDevice: Boolean get() = false
    /** Libera cachés que se pueden volver a crear (la ventana dejó de verse). */
    fun trimMemory() {}
    /** Letra local por prioridad: versión del usuario, .lrc junto al archivo, incrustada y caché. */
    suspend fun readLyrics(track: Track): LyricsDoc? = null
    /** Mejor letra en la web (varias APIs, en orden); se guarda en caché. */
    suspend fun fetchOnlineLyrics(track: Track): LyricsDoc? = null
    /** Todas las versiones que devuelven las APIs para la búsqueda. */
    suspend fun searchLyrics(title: String, artist: String, album: String, durationMs: Long): List<LyricsCandidate> = emptyList()
    /** Guarda la letra elegida o editada por el usuario; null la borra y vuelve a la automática. */
    suspend fun saveUserLyrics(track: Track, text: String?, provider: String?) {}
    fun pickLyricsFile(): String? = null
    /** Analiza una línea en japonés (palabras con su lectura); null si no hay analizador. */
    fun tokenizeJapanese(text: String): List<JpToken>? = null
    /** Traduce las líneas al idioma [lang]; conserva el orden y las líneas vacías. */
    suspend fun translateLines(lines: List<String>, lang: String): LyricsTranslation = error("Traducir no está disponible en esta plataforma")
    suspend fun readTextFile(path: String): String? = null

    fun pickFolder(): String?
    fun pickAudioFiles(): List<String>
    fun pickImageFile(): String? = null
    fun pickArtworkFile(): String? = pickImageFile()
    suspend fun writeTrackMetadata(track: Track): Track = error("Editar etiquetas no está disponible en esta plataforma")
    suspend fun deleteTrack(path: String): Unit = error("Eliminar archivos no está disponible en esta plataforma")
    suspend fun downloadArtwork(url: String): String = error("Descargar portadas no está disponible en esta plataforma")
    fun openImageSearch(
        track: Track,
        source: ImageSearchSource,
        onImageSelected: (String) -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        onError("La búsqueda de imágenes no está disponible en esta plataforma")
    }
    fun readClipboardText(): String? = null
    /** Enlace directo para escuchar [track]; null si no se encuentra con seguridad. */
    suspend fun songLink(track: Track): ShareLink? = null
    /** Sistema operativo, para los reportes («Windows 11»). */
    val systemName: String get() = ""
    fun openLink(url: String): Unit = error("Abrir enlaces no está disponible en esta plataforma")
    fun copyText(text: String): Unit = error("Copiar no está disponible en esta plataforma")
    /** Copia una imagen PNG al portapapeles. */
    fun copyImage(png: ByteArray): Unit = error("Copiar imágenes no está disponible en esta plataforma")
    /** Guarda una imagen PNG donde elija el usuario; false si cancela. */
    fun saveImage(suggestedName: String, png: ByteArray): Boolean = false
    /** Dibuja [content] fuera de pantalla y devuelve el PNG. */
    fun renderImage(width: Dp, height: Dp, scale: Float, content: @Composable () -> Unit): ByteArray = error("Crear imágenes no está disponible en esta plataforma")
    /** Código QR (filas de módulos, true = negro) o null si no se puede generar. */
    fun qrCode(text: String): List<BooleanArray>? = null
    fun searchYouTube(track: Track): Unit = error("La búsqueda de YouTube no está disponible en esta plataforma")
    fun saveTextFile(suggestedName: String, content: String): Boolean
    /** Devuelve (nombre, rutas absolutas) de una playlist M3U elegida por el usuario. */
    fun importM3u(): Pair<String, List<String>>?
    fun revealInExplorer(path: String)

    // ── Mascotas (sistema-de-mascotas.md) ──
    /** Mascotas instaladas por el usuario. */
    fun listPets(): List<InstalledPet> = emptyList()
    /** Importa una carpeta con mascota.json, un mascota.json o un GIF/WebP/APNG/PNG suelto. */
    suspend fun importPet(path: String): PetImportResult = PetImportResult(error = "Importar mascotas no está disponible en esta plataforma")
    fun deletePet(id: String) {}
    /** Instala las mascotas incluidas con la app cuyo id no esté en [skip]. La primera de la lista es la mascota por defecto. */
    suspend fun installBundledPets(skip: Set<String>): List<InstalledPet> = emptyList()
    /** Elige el origen de una mascota (mascota.json o imagen animada). */
    fun pickPetSource(): String? = null
    /** Hoja de sprites decodificada una sola vez (se cachea por ruta). */
    fun petSheet(path: String): ImageBitmap? = null
    /** Accesorios importados por el usuario. */
    fun listAccessories(): List<InstalledAccessory> = emptyList()
    /** Importa una carpeta con accesorio.json o un PNG suelto. */
    suspend fun importAccessory(path: String): AccessoryImportResult = AccessoryImportResult(error = "Importar accesorios no está disponible en esta plataforma")
    fun deleteAccessory(id: String) {}
    fun pickAccessorySource(): String? = null
    /**
     * Arte pixel-art opcional para logros, rangos y compañeros (`achievement/<id>`, `rank/<nivel>`,
     * `companion/<id>`): PNG incluido en la app (`/pixelart/<clave>.png`) o en la carpeta de datos.
     */
    fun pixelArt(key: String): ImageBitmap? = null

    /** [onFullscreenApp]: 0 nada a pantalla completa, 1 en otra pantalla, 2 tapando la ventana de AoiMelody. */
    fun startMediaBridge(onFullscreenApp: (Int) -> Unit = {}, onCommand: (MediaCommand) -> Unit) {}
    fun updateMediaSession(playing: Boolean, track: Track?) {}
    fun stopMediaBridge() {}
    /** Muestra [presence] en el perfil de Discord; null no muestra nada. Con [on] en false se desconecta. */
    fun setDiscord(on: Boolean, presence: DiscordPresence?) {}
    val discordConnected: Boolean get() = false
    /** Baja la prioridad de la app frente al resto (se está jugando) o la devuelve a la normal. */
    fun setLowPriority(low: Boolean) {}
    /** Atajos del modo Gaming (Ctrl+Alt+…): funcionan con el juego delante. */
    fun setGamingKeys(on: Boolean) {}
}

/** Controles de ventana personalizados (barra de título propia). */
class WindowChrome(
    val dragArea: @Composable (modifier: Modifier, content: @Composable () -> Unit) -> Unit,
    val minimize: () -> Unit,
    val toggleMaximize: () -> Unit,
    val close: () -> Unit,
    val isMaximized: () -> Boolean,
)

val LocalPlatform = staticCompositionLocalOf<PlatformServices> { error("Sin plataforma") }
