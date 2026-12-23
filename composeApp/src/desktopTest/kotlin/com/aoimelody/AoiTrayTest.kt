package com.aoimelody

import java.awt.Dimension
import java.awt.Point
import java.awt.Rectangle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AoiTrayTest {
    private val menu = Dimension(248, 228)

    @Test fun `el menu se abre junto al icono sin salirse de la pantalla`() {
        val work = Rectangle(0, 0, 1536, 816)
        // Barra abajo: por encima del puntero y pegado al borde derecho si no cabe centrado
        assertEquals(Point(1288, 588), trayMenuPlace(Point(1500, 840), menu, work))
        // Barra arriba: por debajo
        assertEquals(Point(876, 48), trayMenuPlace(Point(1000, 20), menu, Rectangle(0, 48, 1536, 816)))
        // Segundo monitor a la izquierda
        val left = Rectangle(-1920, 0, 1920, 1032)
        val p = trayMenuPlace(Point(-30, 1050), menu, left)
        assertTrue(left.contains(Rectangle(p, menu)), "$p")
    }

    @Test fun `el icono de la bandeja nunca se agranda`() {
        assertEquals(listOf(16, 20, 24, 28, 32, 40), listOf(1.0, 1.25, 1.5, 1.75, 2.0, 2.25).map { AppIcons.sizeFor(16 * it) })
        assertEquals(10, AppIcons.all.size)
        assertEquals(AppIcons.sizeFor(20.0), AppIcons.tray(1.25).getWidth(null))
    }
}
