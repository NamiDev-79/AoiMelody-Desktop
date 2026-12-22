package com.aoimelody.audio

import com.aoimelody.core.AudioEngine
import com.aoimelody.core.AudioListener
import com.aoimelody.core.EqPresets
import java.io.File
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine
import javax.sound.sampled.UnsupportedAudioFileException
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Motor de audio basado en Java Sound + SPIs (MP3, OGG, FLAC, WAV, AIFF) y
 * FFmpeg para el resto (M4A/AAC, Opus, WebM, WMA, APE…).
 * Decodifica a PCM, aplica ecualizador de 10 bandas y volumen por software,
 * y guarda muestras para el analizador de espectro.
 */
class JavaSoundEngine : AudioEngine {
    override var listener: AudioListener? = null

    @Volatile private var session: Session? = null
    @Volatile private var playbackRate = 1f
    @Volatile private var volume = 0.8f
    @Volatile private var eqEnabled = false
    @Volatile private var eqGains = FloatArray(10)
    @Volatile private var preampDb = 0f
    @Volatile private var eqVersion = 0

    private val ringSize = 1 shl 17
    private val ring = FloatArray(ringSize)
    @Volatile private var ringWritten = 0L
    private val fft = Fft(2048)

    override fun load(path: String, startMs: Long, autoPlay: Boolean) {
        session?.shutdown()
        val s = Session(File(path), startMs.coerceAtLeast(0), autoPlay, playbackRate)
        session = s
        s.start()
    }

    override fun play() { session?.resumePlayback() }
    override fun pause() { session?.pausePlayback() }
    override fun stop() { session?.shutdown(); session = null }
    override fun seekTo(ms: Long) { session?.requestSeek(ms.coerceAtLeast(0)) }
    override fun positionMs(): Long = session?.position() ?: 0L
    override fun setPlaybackRate(rate: Float) {
        val nextRate = rate.coerceIn(0.5f, 2f)
        if (playbackRate == nextRate) return
        playbackRate = nextRate
        val activeSession = session ?: return
        val position = activeSession.position()
        val shouldResume = !activeSession.paused
        load(activeSession.file.absolutePath, position, shouldResume)
    }
    override fun setVolume(volume: Float) { this.volume = volume.coerceIn(0f, 1f) }

    override fun setEqualizer(enabled: Boolean, gainsDb: FloatArray, preampDb: Float) {
        eqEnabled = enabled
        eqGains = gainsDb.copyOf()
        this.preampDb = preampDb
        eqVersion++
    }

    override fun release() { stop() }

    override fun spectrum(out: FloatArray) {
        val s = session
        if (s == null || s.paused || !s.isAlive) { out.fill(0f); return }
        val n = fft.n
        val end = ringWritten - s.bufferedFrames()
        if (end < n) { out.fill(0f); return }
        for (i in 0 until n) {
            val idx = ((end - n + i) and (ringSize - 1).toLong()).toInt()
            fft.re[i] = ring[idx].toDouble()
            fft.im[i] = 0.0
        }
        fft.applyWindow()
        fft.transform()
        val sr = s.sampleRate
        val bins = out.size
        val fMin = 35.0
        val fMax = minOf(16000.0, sr / 2.0)
        val binHz = sr / n
        var prevBin = max(1, (fMin / binHz).toInt())
        for (b in 0 until bins) {
            val f = fMin * (fMax / fMin).pow((b + 1).toDouble() / bins)
            val bin = max(prevBin + 1, (f / binHz).roundToInt()).coerceAtMost(n / 2 - 1)
            var peak = 0.0
            for (k in prevBin until bin) peak = max(peak, fft.magnitude(k))
            prevBin = bin
            val db = 20 * log10(peak / (n / 4.0) + 1e-9)
            // Pequeña inclinación para compensar el espectro rosa típico de la música.
            val tilt = 4.0 * b / bins
            out[b] = (((db + tilt) + 62.0) / 58.0).toFloat().coerceIn(0f, 1f)
        }
    }

    private inner class Session(val file: File, startMs: Long, autoPlay: Boolean, private val playbackRate: Float) : Thread("aoi-audio") {
        @Volatile var running = true
        @Volatile var paused = !autoPlay
        @Volatile private var pendingSeek = -1L
        @Volatile private var basePosMs = startMs
        @Volatile private var baseFrames = 0L
        @Volatile private var line: SourceDataLine? = null
        @Volatile var sampleRate = 44100f
        @Volatile private var framesWritten = 0L
        private val lock = Object()

        init {
            isDaemon = true
            priority = MAX_PRIORITY
        }

        fun position(): Long {
            val l = line ?: return basePosMs
            return basePosMs + ((l.longFramePosition - baseFrames) * playbackRate * 1000.0 / sampleRate).toLong().coerceAtLeast(0)
        }

        fun bufferedFrames(): Long {
            val l = line ?: return 0
            return ((framesWritten - l.longFramePosition).coerceAtLeast(0) * playbackRate).toLong()
        }

        fun pausePlayback() { paused = true }
        fun resumePlayback() { paused = false; synchronized(lock) { lock.notifyAll() } }
        fun requestSeek(ms: Long) { pendingSeek = ms; synchronized(lock) { lock.notifyAll() } }

        fun shutdown() {
            running = false
            synchronized(lock) { lock.notifyAll() }
            line?.let { runCatching { it.stop(); it.flush() } }
        }

        /** true si el flujo actual viene de FFmpeg (ya posicionado al abrir; no hace falta saltar bytes). */
        private var viaFfmpeg = false

        /** Abre el archivo decodificado a PCM. Con FFmpeg el flujo ya empieza en [startMs]. */
        private fun openDecoded(startMs: Long): AudioInputStream {
            val ext = file.extension.lowercase()
            if (ext !in Ffmpeg.javaSoundExtensions) return openFfmpeg(startMs)
            viaFfmpeg = false
            return try {
                openJavaSound()
            } catch (e: UnsupportedAudioFileException) {
                openFfmpeg(startMs)
            }
        }

        private fun openFfmpeg(startMs: Long): AudioInputStream {
            val pcm = Ffmpeg.open(file, startMs)
            viaFfmpeg = true
            val fmt = AudioFormat(pcm.sampleRate.toFloat(), 16, pcm.channels, true, false)
            return AudioInputStream(pcm, fmt, AudioSystem.NOT_SPECIFIED.toLong())
        }

        private fun openJavaSound(): AudioInputStream {
            val src = AudioSystem.getAudioInputStream(file)
            val bf = src.format
            if (bf.encoding == AudioFormat.Encoding.PCM_SIGNED && bf.sampleSizeInBits in listOf(16, 24, 32)) return src
            val target = AudioFormat(AudioFormat.Encoding.PCM_SIGNED, bf.sampleRate, 16, bf.channels, bf.channels * 2, bf.sampleRate, false)
            return try {
                AudioSystem.getAudioInputStream(target, src)
            } catch (e: IllegalArgumentException) {
                AudioSystem.getAudioInputStream(AudioFormat.Encoding.PCM_SIGNED, src)
            }
        }

        private fun skipBytes(stream: AudioInputStream, bytes: Long) {
            var remaining = bytes
            val scratch = ByteArray(32 * 1024)
            while (remaining > 0 && running) {
                val skipped = runCatching { stream.skip(remaining) }.getOrDefault(0L)
                if (skipped > 0) { remaining -= skipped; continue }
                val n = stream.read(scratch, 0, minOf(scratch.size.toLong(), remaining).toInt())
                if (n < 0) break
                remaining -= n
            }
        }

        override fun run() {
            var stream: AudioInputStream? = null
            var l: SourceDataLine? = null
            var ended = false
            try {
                stream = openDecoded(basePosMs)
                val fmt = stream.format
                sampleRate = fmt.sampleRate
                val inCh = fmt.channels
                val outCh = minOf(inCh, 2)
                val bytesPerSample = fmt.sampleSizeInBits / 8
                val frameSize = inCh * bytesPerSample
                val bigEndian = fmt.isBigEndian
                val outFmt = AudioFormat(fmt.sampleRate, 16, outCh, true, false)
                l = AudioSystem.getSourceDataLine(outFmt)
                val bufFrames = (fmt.sampleRate * 0.2f).toInt()
                l.open(outFmt, bufFrames * outFmt.frameSize)
                line = l
                if (basePosMs > 0 && !viaFfmpeg) skipBytes(stream, (basePosMs / 1000.0 * fmt.frameRate).toLong() * frameSize)
                baseFrames = l.longFramePosition
                if (!paused) l.start()

                val inBuf = ByteArray(frameSize * 1024)
                val outBuf = ByteArray(outCh * 2 * 2048)
                var sourcePosition = 0.0
                var eqChain: EqChain? = null
                var eqSeen = -1
                var gainLin = 1.0

                while (running) {
                    val seek = pendingSeek
                    if (seek >= 0) {
                        pendingSeek = -1
                        runCatching { stream?.close() }
                        stream = openDecoded(seek)
                        if (!viaFfmpeg) skipBytes(stream, (seek / 1000.0 * fmt.frameRate).toLong() * frameSize)
                        l.flush()
                        basePosMs = seek
                        baseFrames = l.longFramePosition
                        framesWritten = baseFrames
                        sourcePosition = 0.0
                        eqSeen = -1
                    }
                    if (paused) {
                        if (l.isRunning) l.stop()
                        synchronized(lock) { if (paused && running && pendingSeek < 0) lock.wait(100) }
                        continue
                    }
                    if (!l.isRunning) l.start()

                    if (eqSeen != eqVersion) {
                        eqSeen = eqVersion
                        eqChain = if (eqEnabled) EqChain(fmt.sampleRate, outCh, eqGains, EqPresets.freqs).takeUnless { it.isEmpty } else null
                        gainLin = if (eqEnabled) 10.0.pow(preampDb / 20.0) else 1.0
                    }

                    // Lee frames completos.
                    var read = 0
                    while (read < inBuf.size) {
                        val n = stream!!.read(inBuf, read, inBuf.size - read)
                        if (n < 0) break
                        if (n == 0) break
                        read += n
                    }
                    val frames = read / frameSize
                    if (frames <= 0) {
                        // Fin del archivo: espera a que suene lo que queda en el buffer.
                        val deadline = System.currentTimeMillis() + 4000
                        while (running && pendingSeek < 0 && l.longFramePosition < framesWritten && System.currentTimeMillis() < deadline) {
                            if (paused) { Thread.sleep(30); continue }
                            Thread.sleep(15)
                        }
                        if (pendingSeek >= 0) continue
                        ended = running
                        break
                    }

                    val vol = volume.toDouble().let { it * it } * gainLin
                    val chain = eqChain
                    var o = 0
                    var outputFrames = 0L
                    var ringPos = ringWritten
                    while (sourcePosition < frames) {
                        val sourceFrame = sourcePosition.toInt()
                        val nextFrame = minOf(sourceFrame + 1, frames - 1)
                        val fraction = sourcePosition - sourceFrame
                        var mono = 0.0
                        for (c in 0 until outCh) {
                            val off = sourceFrame * frameSize + c * bytesPerSample
                            val nextOff = nextFrame * frameSize + c * bytesPerSample
                            val first = readSample(inBuf, off, bytesPerSample, bigEndian)
                            var s = if (fraction == 0.0) first else first + (readSample(inBuf, nextOff, bytesPerSample, bigEndian) - first) * fraction
                            if (chain != null) s = chain.process(s, c)
                            mono += s
                            var v = s * vol
                            if (v > 1.0) v = 1.0 else if (v < -1.0) v = -1.0
                            val iv = (v * 32767).toInt()
                            outBuf[o++] = (iv and 0xFF).toByte()
                            outBuf[o++] = ((iv shr 8) and 0xFF).toByte()
                        }
                        ring[(ringPos++ and (ringSize - 1).toLong()).toInt()] = (mono / outCh).toFloat()
                        sourcePosition += playbackRate
                        outputFrames++
                    }
                    ringWritten = ringPos // una escritura volátil por bloque, no por muestra
                    sourcePosition -= frames
                    var written = 0
                    while (written < o && running && pendingSeek < 0) {
                        written += l.write(outBuf, written, o - written)
                        if (paused) break
                    }
                    framesWritten += outputFrames
                }
            } catch (e: UnsupportedAudioFileException) {
                if (session === this) listener?.onError("Formato no soportado: ${file.name}")
            } catch (e: InterruptedException) {
                // cerrado
            } catch (e: Throwable) {
                if (running && session === this) listener?.onError("${file.name}: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                runCatching { stream?.close() }
                runCatching { l?.stop(); l?.close() }
                line = null
            }
            if (ended && session === this) listener?.onEnded()
        }
    }

    private fun readSample(buf: ByteArray, off: Int, bytes: Int, bigEndian: Boolean): Double {
        return when (bytes) {
            2 -> {
                val v = if (bigEndian) (buf[off].toInt() shl 8) or (buf[off + 1].toInt() and 0xFF)
                else (buf[off + 1].toInt() shl 8) or (buf[off].toInt() and 0xFF)
                v / 32768.0
            }
            3 -> {
                val v = if (bigEndian) (buf[off].toInt() shl 16) or ((buf[off + 1].toInt() and 0xFF) shl 8) or (buf[off + 2].toInt() and 0xFF)
                else (buf[off + 2].toInt() shl 16) or ((buf[off + 1].toInt() and 0xFF) shl 8) or (buf[off].toInt() and 0xFF)
                v / 8388608.0
            }
            4 -> {
                val v = if (bigEndian) (buf[off].toInt() shl 24) or ((buf[off + 1].toInt() and 0xFF) shl 16) or ((buf[off + 2].toInt() and 0xFF) shl 8) or (buf[off + 3].toInt() and 0xFF)
                else (buf[off + 3].toInt() shl 24) or ((buf[off + 2].toInt() and 0xFF) shl 16) or ((buf[off + 1].toInt() and 0xFF) shl 8) or (buf[off].toInt() and 0xFF)
                v / 2147483648.0
            }
            1 -> buf[off] / 128.0
            else -> 0.0
        }
    }
}
