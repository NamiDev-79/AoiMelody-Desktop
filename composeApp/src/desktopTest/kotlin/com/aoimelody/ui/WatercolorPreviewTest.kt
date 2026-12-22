package com.aoimelody.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import com.aoimelody.ui.components.WashStyles
import com.aoimelody.ui.components.renderWatercolor
import com.aoimelody.ui.components.washPalette
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Dibuja cada estilo de mancha sobre papel claro para revisarlo a ojo (salida en build/watercolor). */
class WatercolorPreviewTest {
    @Test
    fun rendersEveryStyle() {
        val base = listOf(Color(0xFF3FC1E0), Color(0xFF2F6FE0), Color(0xFF1C3FAF))
        val out = File("build/watercolor").apply { mkdirs() }
        for (style in 1 until WashStyles.names.size) {
            val img = renderWatercolor(style, washPalette(style, 0, base, dark = false), seed = 7).toAwtImage()
            assertEquals(1152, img.width)
            val paper = BufferedImage(img.width, img.height, BufferedImage.TYPE_INT_RGB)
            paper.createGraphics().apply { color = java.awt.Color(0xFAF7F2); fillRect(0, 0, img.width, img.height); drawImage(img, 0, 0, null); dispose() }
            ImageIO.write(paper, "png", File(out, "style$style.png"))
        }
    }

    /** El fondo desenfocado una sola vez: opaco hasta el borde y con la misma luz media que el original. */
    @Test
    fun bakedBlurKeepsEdgesAndTone() {
        val src = androidx.compose.ui.graphics.ImageBitmap(200, 200)
        androidx.compose.ui.graphics.Canvas(src).apply {
            drawRect(0f, 0f, 200f, 200f, androidx.compose.ui.graphics.Paint().apply { color = Color.White })
            drawRect(0f, 0f, 100f, 200f, androidx.compose.ui.graphics.Paint().apply { color = Color.Black })
        }
        for (sigma in listOf(2f, 15f, 60f)) {
            val img = com.aoimelody.platform.blurBitmap(src, 1200, 800, sigma, fit = false).toAwtImage()
            val lum = { x: Int, y: Int -> img.getRGB(x, y) and 0xFF }
            for (x in listOf(0, img.width - 1)) for (y in listOf(0, img.height - 1)) assertEquals(255, img.getRGB(x, y) ushr 24, "borde opaco, sigma $sigma")
            assertTrue(lum(0, 0) < 12 && lum(img.width - 1, img.height - 1) > 243, "extremos, sigma $sigma")
            val mean = (0 until img.width).map { lum(it, img.height / 2) }.average()
            assertTrue(mean in 122.0..133.0, "media $mean, sigma $sigma")
        }
    }
}
