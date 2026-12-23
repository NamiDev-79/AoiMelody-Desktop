package com.aoimelody

import com.aoimelody.ui.fittingScale
import java.awt.Dimension
import java.awt.Rectangle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WindowFitTest {
    /** Áreas útiles (en dp) de pantallas habituales, con barra de tareas y distintas escalas de Windows. */
    private val screens = listOf(1366 to 720, 1093 to 574, 911 to 472, 1280 to 680, 1024 to 560, 800 to 560, 1536 to 816, 1920 to 1032)

    @Test fun `la ventana nunca es mayor que la pantalla`() {
        for ((w, h) in screens) {
            val fit = windowFit(Dimension(w, h))
            assertTrue(fit.size.width <= w && fit.size.height <= h, "$w x $h -> ${fit.size}")
            assertTrue(fit.min.width <= w && fit.min.height <= h, "mínimo en $w x $h -> ${fit.min}")
            assertTrue(fit.min.width <= fit.size.width && fit.min.height <= fit.size.height)
        }
    }

    @Test fun `en pantallas grandes abre al tamaño de siempre y en pequeñas maximizada`() {
        val big = windowFit(Dimension(1920, 1032))
        assertEquals(Dimension(1360, 860), big.size)
        assertFalse(big.maximized)
        // Justo cabe (1080p al 125 % con la barra de tareas oculta): se queda como siempre
        assertEquals(WindowFit(Dimension(1360, 860), Dimension(860, 540), maximized = false), windowFit(Dimension(1536, 864)))
        assertTrue(windowFit(Dimension(1366, 720)).maximized)
    }

    @Test fun `una ventana que se sale vuelve a la pantalla`() {
        val work = Rectangle(100, 0, 1366, 720)
        assertEquals(Rectangle(100, 0, 1366, 720), keepInside(Rectangle(-50, -20, 1500, 900), work))
        assertEquals(Rectangle(666, 120, 800, 600), keepInside(Rectangle(1200, 500, 800, 600), work))
        assertEquals(Rectangle(200, 50, 800, 600), keepInside(Rectangle(200, 50, 800, 600), work))
    }

    @Test fun `la escala solo baja si no cabe y nunca sube la elegida`() {
        assertEquals(1f, fittingScale(1360f, 860f, 1f))
        assertEquals(1f, fittingScale(1366f, 720f, 1f))
        assertEquals(0.9f, fittingScale(1920f, 1032f, 0.9f))
        assertEquals(0.8f, fittingScale(860f, 540f, 1.3f), 0.01f)
        assertTrue(fittingScale(1366f, 720f, 1.3f) < 1.3f)
        assertEquals(1f, fittingScale(0f, 0f, 1f))
    }
}
