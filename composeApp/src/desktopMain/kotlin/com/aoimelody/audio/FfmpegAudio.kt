package com.aoimelody.audio

import org.bytedeco.ffmpeg.global.avutil
import org.bytedeco.javacv.FFmpegFrameGrabber
import org.bytedeco.javacv.FrameGrabber
import java.io.File
import java.io.InputStream
import java.nio.ShortBuffer

/**
 * Decodificación vía FFmpeg (JavaCV) para todo lo que Java Sound no entiende:
 * M4A/AAC/ALAC, Opus, WebM, WMA, APE, WavPack, AC3…
 */
object Ffmpeg {
    /** Formatos que Java Sound (+SPIs) decodifica bien; el resto va por FFmpeg. */
    val javaSoundExtensions = setOf("mp3", "flac", "ogg", "oga", "wav", "aiff", "aif")

    val extraExtensions = setOf(
        "m4a", "m4b", "mp4", "aac", "adts", "alac", "opus", "webm", "weba", "mka", "wma",
        "ape", "wv", "ac3", "eac3", "dts", "aifc", "amr", "3gp", "caf", "tta", "mpc", "ogx", "spx", "mp2",
    )

    private val init by lazy {
        runCatching { avutil.av_log_set_level(avutil.AV_LOG_QUIET) }
        true
    }

    fun open(file: File, startMs: Long): FfmpegPcmStream {
        init
        return FfmpegPcmStream(file, startMs)
    }

    class Probe(
        val durationMs: Long,
        val sampleRate: Int,
        val bitrate: Int,
        val codec: String,
        val tags: Map<String, String>,
    )

    /** Lee duración y etiquetas con FFmpeg (respaldo cuando jaudiotagger no puede). */
    fun probe(file: File): Probe? = runCatching {
        init
        val g = FFmpegFrameGrabber(file)
        try {
            g.start()
            val tags = HashMap<String, String>()
            (g.metadata ?: emptyMap()).forEach { (k, v) -> if (v != null) tags[k.lowercase()] = v }
            (g.audioMetadata ?: emptyMap()).forEach { (k, v) -> if (v != null) tags.putIfAbsent(k.lowercase(), v) }
            Probe(
                durationMs = g.lengthInTime / 1000,
                sampleRate = g.sampleRate,
                bitrate = g.audioBitrate / 1000,
                codec = g.audioCodecName ?: "",
                tags = tags,
            )
        } finally {
            runCatching { g.stop() }
            runCatching { g.release() }
        }
    }.getOrNull()
}

/** Flujo PCM 16-bit little-endian estéreo decodificado por FFmpeg. */
class FfmpegPcmStream(file: File, startMs: Long) : InputStream() {
    private val grabber = FFmpegFrameGrabber(file)
    val sampleRate: Int
    val channels = 2
    private var buf = ByteArray(0)
    private var pos = 0
    private var len = 0
    private var eof = false

    init {
        grabber.sampleMode = FrameGrabber.SampleMode.SHORT
        grabber.audioChannels = channels
        grabber.start()
        if (grabber.audioChannels <= 0) {
            close()
            throw IllegalStateException("El archivo no contiene audio")
        }
        sampleRate = grabber.sampleRate
        if (startMs > 0) grabber.setAudioTimestamp(startMs * 1000L)
    }

    private fun fill(): Boolean {
        while (!eof) {
            val frame = grabber.grabSamples()
            if (frame == null) { eof = true; return false }
            val sb = frame.samples?.getOrNull(0) as? ShortBuffer ?: continue
            val start = sb.position()
            val n = sb.limit() - start
            if (n <= 0) continue
            if (buf.size < n * 2) buf = ByteArray(n * 2)
            var o = 0
            for (i in 0 until n) {
                val v = sb.get(start + i).toInt()
                buf[o++] = (v and 0xFF).toByte()
                buf[o++] = ((v shr 8) and 0xFF).toByte()
            }
            pos = 0
            len = o
            return true
        }
        return false
    }

    override fun read(): Int {
        if (pos >= len && !fill()) return -1
        return buf[pos++].toInt() and 0xFF
    }

    override fun read(b: ByteArray, off: Int, n: Int): Int {
        if (n == 0) return 0
        if (pos >= len && !fill()) return -1
        val c = minOf(n, len - pos)
        System.arraycopy(buf, pos, b, off, c)
        pos += c
        return c
    }

    override fun close() {
        runCatching { grabber.stop() }
        runCatching { grabber.release() }
    }
}
