package com.aoimelody.platform

import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ArtThumbsTest {
    private val dir: File = Files.createTempDirectory("aoi-thumbs").toFile()

    private fun image(side: Int, color: Int): Image = Surface.makeRasterN32Premul(side, side).let { it.canvas.clear(color); it.makeImageSnapshot() }

    @Test fun `guarda la miniatura y la olvida si cambia la caratula`() {
        val art = File(dir, "portada.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val thumbs = ArtThumbs(File(dir, "thumbs"))
        assertNull(thumbs.read(art, 112))
        thumbs.write(art, 112, image(112, 0xFF2060C0.toInt()), opaque = true)
        val saved = Image.makeFromEncoded(assertNotNull(thumbs.read(art, 112)))
        assertEquals(112, saved.width)
        assertNull(thumbs.read(art, 200), "cada tamaño es una miniatura distinta")
        art.writeBytes(byteArrayOf(1, 2, 3, 4))
        assertNull(thumbs.read(art, 112), "la carátula ya no es la misma")
    }

    @Test fun `conserva la transparencia`() {
        val art = File(dir, "logo.png").apply { writeBytes(byteArrayOf(9)) }
        val thumbs = ArtThumbs(File(dir, "thumbs2"))
        thumbs.write(art, 64, image(64, 0x00000000), opaque = false)
        val bytes = assertNotNull(thumbs.read(art, 64))
        assertEquals(0x89.toByte(), bytes[0], "debe ser ${EncodedImageFormat.PNG}")
    }

    @Test fun `las grandes no se guardan`() {
        val art = File(dir, "grande.jpg").apply { writeBytes(byteArrayOf(5)) }
        val thumbs = ArtThumbs(File(dir, "thumbs3"))
        thumbs.write(art, 900, image(900, 0xFF000000.toInt()), opaque = true)
        assertNull(thumbs.read(art, 900))
    }
}
