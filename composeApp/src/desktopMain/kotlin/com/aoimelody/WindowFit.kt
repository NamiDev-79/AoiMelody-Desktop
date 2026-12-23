package com.aoimelody

import java.awt.Dimension
import java.awt.GraphicsConfiguration
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.awt.Toolkit

/** Tamaño cómodo de la ventana principal y el menor al que se puede reducir (en dp). */
private const val IDEAL_W = 1360
private const val IDEAL_H = 860
private const val MIN_W = 860
private const val MIN_H = 540

/** Cómo abrir la ventana en una pantalla: nunca más grande que el espacio que deja la barra de tareas. */
data class WindowFit(val size: Dimension, val min: Dimension, val maximized: Boolean)

/** [work] es el área útil de la pantalla, sin la barra de tareas. */
fun windowFit(work: Dimension): WindowFit {
    val min = Dimension(minOf(MIN_W, work.width), minOf(MIN_H, work.height))
    // Si el tamaño cómodo no cabe, lo mejor es aprovechar toda la pantalla
    val maximized = work.width < IDEAL_W || work.height < IDEAL_H
    // Tamaño al que vuelve si se restaura: con un margen, para poder moverla
    fun fit(ideal: Int, low: Int, room: Int) = if (ideal <= room) ideal else (room * 9 / 10).coerceIn(low, room)
    return WindowFit(Dimension(fit(IDEAL_W, min.width, work.width), fit(IDEAL_H, min.height, work.height)), min, maximized)
}

/** Mueve y encoge [window] lo justo para que quede entera dentro de [work]. */
fun keepInside(window: Rectangle, work: Rectangle): Rectangle {
    val w = minOf(window.width, work.width)
    val h = minOf(window.height, work.height)
    return Rectangle(window.x.coerceIn(work.x, work.x + work.width - w), window.y.coerceIn(work.y, work.y + work.height - h), w, h)
}

/** Área útil de la pantalla de [gc] (por defecto, la principal). */
fun workArea(gc: GraphicsConfiguration? = null): Rectangle {
    val g = gc ?: GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.defaultConfiguration
    val b = g.bounds
    val i = Toolkit.getDefaultToolkit().getScreenInsets(g)
    return Rectangle(b.x + i.left, b.y + i.top, b.width - i.left - i.right, b.height - i.top - i.bottom)
}

/**
 * Sitio de la barra del modo Gaming con tamaño [w]×[h] sabiendo dónde está en reposo ([bar]): crece hacia el
 * centro de la pantalla, sin moverse de la esquina que tiene más cerca.
 */
fun gamingPlace(bar: Rectangle, w: Int, h: Int, screen: Rectangle): Rectangle = keepInside(resizeFromCorner(bar, w, h, screen), screen)

/** Lo contrario: dónde queda la barra en reposo si la ventana, abierta, se arrastró hasta [window]. */
fun gamingBarAt(window: Rectangle, w: Int, h: Int, screen: Rectangle): Rectangle = keepInside(resizeFromCorner(window, w, h, screen), screen)

private fun resizeFromCorner(r: Rectangle, w: Int, h: Int, screen: Rectangle) = Rectangle(
    if (r.centerX > screen.centerX) r.x + r.width - w else r.x,
    if (r.centerY > screen.centerY) r.y + r.height - h else r.y, w, h,
)
