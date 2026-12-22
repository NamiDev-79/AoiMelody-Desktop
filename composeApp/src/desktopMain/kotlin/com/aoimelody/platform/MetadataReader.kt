package com.aoimelody.platform

import com.aoimelody.audio.Ffmpeg
import com.aoimelody.model.Track
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.Tag
import org.jaudiotagger.tag.images.ArtworkFactory
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.sound.sampled.AudioSystem

/** Lee etiquetas, duración y carátulas usando jaudiotagger. */
class MetadataReader(private val artDir: File) {
    private val albumArt = ConcurrentHashMap<String, String>()
    private val noArt = "<none>"

    fun read(file: File, now: Long): Track {
        var title = file.nameWithoutExtension
        var artist = ""
        var album = ""
        var albumArtist = ""
        var genre = ""
        var year = 0
        var trackNo = 0
        var discNo = 0
        var durationMs = 0L
        var bitrate = 0
        var sampleRate = 0
        var format = file.extension.uppercase()
        var artBytes: ByteArray? = null
        try {
            val af = AudioFileIO.read(file)
            val h = af.audioHeader
            durationMs = runCatching { (h.preciseTrackLength * 1000).toLong() }.getOrElse { h.trackLength * 1000L }
            bitrate = runCatching { h.bitRateAsNumber.toInt() }.getOrDefault(0)
            sampleRate = runCatching { h.sampleRateAsNumber }.getOrDefault(0)
            format = runCatching { h.format }.getOrNull()?.takeIf { it.isNotBlank() }?.let { shortFormat(it, file) } ?: format
            val tag: Tag? = af.tag
            if (tag != null) {
                fun g(k: FieldKey) = runCatching { tag.getFirst(k) }.getOrNull()?.trim().orEmpty()
                title = g(FieldKey.TITLE).ifBlank { title }
                artist = g(FieldKey.ARTIST)
                album = g(FieldKey.ALBUM)
                albumArtist = g(FieldKey.ALBUM_ARTIST)
                genre = cleanGenre(g(FieldKey.GENRE))
                year = g(FieldKey.YEAR).take(4).toIntOrNull() ?: 0
                trackNo = g(FieldKey.TRACK).substringBefore('/').trim().toIntOrNull() ?: 0
                discNo = g(FieldKey.DISC_NO).substringBefore('/').trim().toIntOrNull() ?: 0
                artBytes = runCatching { tag.firstArtwork?.binaryData }.getOrNull()
            }

        } catch (e: Throwable) {
            durationMs = fallbackDuration(file)
        }
        if (durationMs <= 0) durationMs = fallbackDuration(file)
        // Respaldo con FFmpeg: formatos que jaudiotagger no entiende (Opus, WebM, APE…) o sin duración.
        if (durationMs <= 0 || (artist.isBlank() && album.isBlank())) {
            Ffmpeg.probe(file)?.let { p ->
                if (durationMs <= 0) durationMs = p.durationMs
                if (bitrate <= 0) bitrate = p.bitrate
                if (sampleRate <= 0) sampleRate = p.sampleRate
                val t = p.tags
                if (title == file.nameWithoutExtension) t["title"]?.takeIf { it.isNotBlank() }?.let { title = it.trim() }
                if (artist.isBlank()) artist = t["artist"]?.trim().orEmpty()
                if (album.isBlank()) album = t["album"]?.trim().orEmpty()
                if (albumArtist.isBlank()) albumArtist = (t["album_artist"] ?: t["albumartist"])?.trim().orEmpty()
                if (genre.isBlank()) genre = t["genre"]?.trim().orEmpty()
                if (year == 0) year = (t["date"] ?: t["year"])?.take(4)?.toIntOrNull() ?: 0
                if (trackNo == 0) trackNo = t["track"]?.substringBefore('/')?.trim()?.toIntOrNull() ?: 0
                if (discNo == 0) discNo = t["disc"]?.substringBefore('/')?.trim()?.toIntOrNull() ?: 0
                if (format == file.extension.uppercase() && p.codec.isNotBlank()) format = shortFormat(p.codec, file)
            }
        }
        if (artist.isBlank() && title == file.nameWithoutExtension && title.contains(" - ")) {
            artist = title.substringBefore(" - ").trim()
            title = title.substringAfter(" - ").trim()
        }
        val tmp = Track(id = file.absolutePath, title = title, artist = artist, album = album, albumArtist = albumArtist)
        val artKey = if (album.isNotBlank()) tmp.albumKey else file.absolutePath.lowercase()
        val artPath = resolveArt(artKey, artBytes, file.parentFile)
        return Track(
            id = file.absolutePath,
            title = title,
            artist = artist,
            album = album,
            albumArtist = albumArtist,
            genre = genre,
            year = year,
            trackNo = trackNo,
            discNo = discNo,
            durationMs = durationMs,
            bitrate = bitrate,
            sampleRate = sampleRate,
            format = format,
            artPath = artPath,
            folder = file.parentFile?.absolutePath ?: "",
            fileSize = file.length(),
            lastModified = file.lastModified(),
            addedAt = now,
        )
    }

    fun write(track: Track): Track {
        val file = File(track.path)
        val audioFile = AudioFileIO.read(file)
        val tag = audioFile.tagOrCreateAndSetDefault
        fun set(key: FieldKey, value: String) {
            if (value.isBlank()) tag.deleteField(key) else tag.setField(key, value)
        }
        set(FieldKey.TITLE, track.title)
        set(FieldKey.ARTIST, track.artist)
        set(FieldKey.ALBUM, track.album)
        set(FieldKey.ALBUM_ARTIST, track.albumArtist)
        set(FieldKey.GENRE, track.genre)
        set(FieldKey.YEAR, track.year.takeIf { it > 0 }?.toString().orEmpty())
        set(FieldKey.TRACK, track.trackNo.takeIf { it > 0 }?.toString().orEmpty())
        set(FieldKey.DISC_NO, track.discNo.takeIf { it > 0 }?.toString().orEmpty())
        if (track.artPath != null) {
            tag.deleteArtworkField()
            tag.setField(ArtworkFactory.createArtworkFromFile(File(track.artPath)))
        }
        AudioFileIO.write(audioFile)
        albumArt.clear()
        return read(file, track.addedAt).copy(addedAt = track.addedAt)
    }

    private fun shortFormat(f: String, file: File): String {
        val l = f.lowercase()
        return when {
            "mpeg" in l || "mp3" in l -> "MP3"
            "flac" in l -> "FLAC"
            "ogg" in l || "vorbis" in l -> "OGG"
            "wav" in l -> "WAV"
            "aiff" in l -> "AIFF"
            "alac" in l -> "ALAC"
            "aac" in l || "mp4" in l -> "AAC"
            "opus" in l -> "OPUS"
            "wma" in l -> "WMA"
            "ape" in l || "monkey" in l -> "APE"
            else -> file.extension.uppercase()
        }
    }

    private fun cleanGenre(g: String): String {
        // ID3v1 numérico: "(13)" o "13"
        val num = g.removePrefix("(").substringBefore(")").toIntOrNull()
        return if (num != null && g.length <= 5) {
            runCatching { org.jaudiotagger.tag.reference.GenreTypes.getInstanceOf().getValueForId(num) }.getOrNull() ?: g
        } else g
    }

    private fun fallbackDuration(file: File): Long = runCatching {
        val ff = AudioSystem.getAudioFileFormat(file)
        val micros = ff.properties()["duration"] as? Long
        when {
            micros != null -> micros / 1000
            ff.frameLength > 0 -> (ff.frameLength / ff.format.frameRate * 1000).toLong()
            else -> 0L
        }
    }.getOrDefault(0L)

    private fun resolveArt(key: String, bytes: ByteArray?, folder: File?): String? {
        albumArt[key]?.let { return if (it == noArt) null else it }
        var result: String? = null
        if (bytes != null && bytes.size > 64) {
            val f = File(artDir, md5(key) + "_" + md5(bytes) + ".img")
            if (!f.exists()) runCatching { f.writeBytes(bytes) }
            if (f.exists()) result = f.absolutePath
        }
        if (result == null && folder != null) {
            val names = listOf("cover", "folder", "front", "album", "albumart")
            result = folder.listFiles()?.firstOrNull { c ->
                c.isFile && c.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp") &&
                    names.any { c.nameWithoutExtension.lowercase().startsWith(it) }
            }?.absolutePath
        }
        albumArt[key] = result ?: noArt
        return result
    }

    /** Comentario del archivo: yt-dlp guarda ahí la dirección de la que se descargó. */
    fun readComment(file: File): String? = runCatching {
        AudioFileIO.read(file).tag?.getAll(FieldKey.COMMENT)?.joinToString("\n")?.takeIf { it.isNotBlank() }
    }.getOrNull()

    fun readEmbeddedLyrics(file: File): String? = runCatching {
        AudioFileIO.read(file).tag?.getFirst(FieldKey.LYRICS)?.takeIf { it.isNotBlank() }
    }.getOrNull()

    companion object {
        fun md5(s: String): String {
            val d = MessageDigest.getInstance("MD5").digest(s.toByteArray())
            return d.joinToString("") { "%02x".format(it) }
        }

        private fun md5(bytes: ByteArray): String {
            val d = MessageDigest.getInstance("MD5").digest(bytes)
            return d.joinToString("") { "%02x".format(it) }
        }
    }
}
