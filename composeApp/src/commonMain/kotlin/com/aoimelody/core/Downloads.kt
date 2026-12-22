package com.aoimelody.core

import kotlinx.serialization.Serializable

@Serializable
enum class DownloadStatus { QUEUED, DOWNLOADING, PROCESSING, DONE, ERROR, CANCELLED }

/** Formato de salida. [ytdlp] es el valor que recibe `--audio-format`. */
enum class DownloadFormat(val id: String, val label: String, val ytdlp: String, val embedsCover: Boolean = true) {
    M4A("m4a", "M4A", "m4a"),
    BEST("best", "Mejor (original)", "best"),
    MP3("mp3", "MP3", "mp3"),
    OPUS("opus", "Opus", "opus"),
    FLAC("flac", "FLAC", "flac"),
    WAV("wav", "WAV", "wav", embedsCover = false);

    companion object {
        fun byId(id: String) = entries.firstOrNull { it.id == id } ?: M4A
    }
}

@Serializable
data class DownloadItem(
    val id: String,
    val url: String,
    val title: String = "",
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progress: Float = 0f,
    val speed: String = "",
    val eta: String = "",
    val format: String = "m4a",
    val folder: String = "",
    val playlist: Boolean = false,
    val itemIndex: Int = 0,
    val itemCount: Int = 0,
    val filePath: String? = null,
    val error: String? = null,
    val createdAt: Long = 0,
    val finishedAt: Long = 0,
) {
    val active: Boolean get() = status == DownloadStatus.QUEUED || status == DownloadStatus.DOWNLOADING || status == DownloadStatus.PROCESSING
}

class DownloadRequest(val url: String, val format: DownloadFormat, val folder: String, val playlist: Boolean)

/** Eventos que emite el servicio mientras descarga (se invocan desde un hilo de fondo). */
sealed interface DownloadEvent {
    data class Title(val title: String, val index: Int, val count: Int) : DownloadEvent
    data class Progress(val fraction: Float, val speed: String, val eta: String) : DownloadEvent
    data object Processing : DownloadEvent
    data class Output(val path: String) : DownloadEvent
}

/** Descargador externo (yt-dlp). Independiente de la plataforma. */
interface DownloaderService {
    fun isToolInstalled(): Boolean
    /** Ruta donde vive (o vivirá) el ejecutable de yt-dlp. */
    fun toolLocation(): String
    suspend fun toolVersion(): String?
    /** Descarga yt-dlp desde GitHub a la carpeta raíz de la app y verifica su SHA-256. Devuelve la versión. */
    suspend fun installTool(onProgress: (Float) -> Unit): Result<String>
    /** Actualiza yt-dlp en el sitio (`-U`). Devuelve la versión resultante. */
    suspend fun updateTool(): Result<String>

    fun hasCookies(): Boolean
    /** null = el usuario canceló, true = importadas, false = el archivo no es un cookies.txt válido. */
    fun importCookies(): Boolean?
    fun removeCookies()

    /** Cancelable: cancelar la corrutina mata el proceso. Devuelve las rutas de los archivos generados. */
    suspend fun download(request: DownloadRequest, onEvent: (DownloadEvent) -> Unit): Result<List<String>>
    /** Mata cualquier proceso activo (al cerrar la app). */
    fun cancelAll()
}
