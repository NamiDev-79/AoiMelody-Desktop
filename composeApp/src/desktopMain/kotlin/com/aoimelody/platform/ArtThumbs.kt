package com.aoimelody.platform

import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/** Miniaturas más grandes que esto no compensan: se piden una a una. */
private const val MAX_SIDE = 400
private const val MAX_FILES = 4000

/**
 * Carátulas ya reducidas, en disco. Leer y reducir la original cada vez que aparece una lista cuesta entre cinco y
 * diez veces más. La clave incluye fecha y tamaño del original: si cambia, se hace otra. Se puede borrar sin perder nada.
 */
class ArtThumbs(private val dir: File) {
    init {
        if (!dir.mkdirs()) runCatching {
            val all = dir.listFiles().orEmpty()
            if (all.size > MAX_FILES) all.sortedBy { it.lastModified() }.take(all.size - MAX_FILES / 2).forEach { it.delete() }
        }
    }

    private fun fileFor(art: File, side: Int): File {
        val key = "${art.path}|${art.lastModified()}|${art.length()}|$side"
        val name = MessageDigest.getInstance("SHA-1").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(dir, name)
    }

    fun read(art: File, side: Int): ByteArray? =
        if (side > MAX_SIDE) null else runCatching { fileFor(art, side).readBytes() }.getOrNull()?.takeIf { it.isNotEmpty() }

    fun write(art: File, side: Int, img: Image, opaque: Boolean) {
        if (side > MAX_SIDE) return
        runCatching {
            // Con transparencia, PNG; el resto, JPEG de calidad alta
            val data = (if (opaque) img.encodeToData(EncodedImageFormat.JPEG, 92) else img.encodeToData(EncodedImageFormat.PNG)) ?: return
            val target = fileFor(art, side)
            val tmp = File.createTempFile("mini", null, dir)
            tmp.writeBytes(data.bytes)
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
}
