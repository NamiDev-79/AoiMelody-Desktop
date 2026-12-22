package com.aoimelody.ui

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.aoimelody.ui.components.drawMesh
import com.aoimelody.ui.components.smoothCurve
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Curvas del visualizador dibujadas con triángulos (imagen en build/curvas para revisarla a ojo). */
class CurveMeshTest {
    private val w = 600
    private val h = 200
    private val ys = FloatArray(25) { 100f - 60f * abs(sin(it * 0.7f)) }

    private fun paint(draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) = ImageBitmap(w, h).also {
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(it), Size(w.toFloat(), h.toFloat()), draw)
    }.toAwtImage()

    @Test
    fun curvePassesThroughEveryValue() {
        val c = smoothCurve(ys, w.toFloat())
        for (i in ys.indices) {
            assertEquals(i * w / 24f, c[i * 16], 0.05f)
            assertEquals(ys[i], c[i * 16 + 1], 0.01f)
        }
        for (k in 1 until c.size / 2) assertTrue(c[k * 2] > c[k * 2 - 2], "la x siempre avanza")
    }

    @Test
    fun fillsBelowTheCurveOnlyWithItsOwnColors() {
        val curve = smoothCurve(ys, w.toFloat())
        val img = paint { drawMesh { fillBelow(curve, h.toFloat(), Color.Red, Color.Blue); stroke(curve, 3f) { Color.Green } } }
        ImageIO.write(img, "png", File("build/curvas").apply { mkdirs() }.let { File(it, "onda.png") })
        for (i in 1 until 24) {
            val x = i * w / 24
            val y = ys[i].toInt()
            assertEquals(0, img.getRGB(x, y - 6) ushr 24, "vacío por encima, x=$x")
            assertEquals(0xFF00FF00.toInt(), img.getRGB(x, y), "trazo, x=$x")
            assertEquals(255, img.getRGB(x, y + 8) ushr 24, "relleno opaco, x=$x")
        }
        val top = java.awt.Color(img.getRGB(w / 2, 110))
        val low = java.awt.Color(img.getRGB(w / 2, h - 2))
        assertTrue(top.red > low.red && low.blue > 240, "degradado de arriba ($top) abajo ($low)")
    }
}
