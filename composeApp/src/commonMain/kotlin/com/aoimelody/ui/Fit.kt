package com.aoimelody.ui

/** Espacio (en dp) para el que están pensadas las pantallas; por debajo se reduce la escala en vez de cortar cosas. */
private const val DESIGN_W = 1080f
private const val DESIGN_H = 670f

/** Por debajo de esto el texto dejaría de leerse bien. */
private const val MIN_SCALE = 0.8f

/**
 * Escala que se usa de verdad en una ventana de [widthDp] × [heightDp]: la elegida por el usuario ([chosen]) si cabe,
 * y si no, la mayor con la que el contenido entra entero.
 */
internal fun fittingScale(widthDp: Float, heightDp: Float, chosen: Float): Float {
    if (widthDp <= 0f || heightDp <= 0f) return chosen
    val room = minOf(widthDp / DESIGN_W, heightDp / DESIGN_H)
    return minOf(chosen, room.coerceAtLeast(MIN_SCALE))
}

/** Ancho (en dp, ya con la escala aplicada) a partir del cual sobra sitio para menús y barras completos. */
internal const val ROOMY_W = 1240f
