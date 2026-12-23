package com.aoimelody.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.aoimelody.core.PetState
import com.aoimelody.ui.theme.LocalAoi
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val HEART = listOf("0110110", "1111111", "1111111", "0111110", "0011100", "0001000")
private val NOTE = listOf("001111", "001001", "001001", "001001", "111011", "111011")
private val ZED = listOf("1111", "0010", "0100", "1111")

private fun DrawScope.sprite(art: List<String>, x: Float, y: Float, unit: Int, color: Color) {
    val ox = (x / unit).roundToInt() * unit; val oy = (y / unit).roundToInt() * unit
    art.forEachIndexed { r, row -> row.forEachIndexed { i, ch -> if (ch == '1') drawRect(color, Offset((ox + i * unit).toFloat(), (oy + r * unit).toFloat()), Size(unit.toFloat(), unit.toFloat())) } }
}

/** Cuánto dura una tanda de corazones, en ticks del reloj de la mascota (125 ms). */
private const val HEART_TICKS = 12

/**
 * Notas cuando baila, zetas cuando duerme y corazones al tocarla ([touchedAt]: tick de la última caricia, o -1).
 * Va al paso del reloj de la mascota y, si no hay nada que mostrar, no vuelve a dibujarse.
 */
@Composable
fun PetEffects(touchedAt: Long, unit: Int, modifier: Modifier = Modifier) {
    val brain = LocalController.current.pet
    val c = LocalAoi.current
    val still = petStill()
    val active = LocalUiActive.current
    val step by rememberQuiet(still, brain, active, touchedAt) {
        val love = touchedAt >= 0 && brain.tick - touchedAt < HEART_TICKS
        when {
            still || !active() -> -1L
            love || brain.state == PetState.DANCE -> brain.tick
            brain.state == PetState.SLEEP -> brain.tick / 4 * 4
            else -> -1L
        }
    }
    Canvas(modifier) {
        if (step < 0) return@Canvas
        val w = size.width; val h = size.height
        val age = step - touchedAt
        if (touchedAt >= 0 && age in 0 until HEART_TICKS) {
            val t = age / HEART_TICKS.toFloat()
            for (i in 0 until 5) sprite(HEART, w * (0.18f + 0.15f * i), h * (0.42f - 0.36f * t - 0.07f * (i % 2)), unit, Color(0xFFFF5C8A).copy(alpha = 1f - t * t))
        }
        when (brain.state) {
            PetState.DANCE -> for (i in 0 until 4) {
                val t = ((step + i * 8) % 32) / 32f
                val side = if (i % 2 == 0) 0.06f + 0.05f * i else 0.80f + 0.03f * i
                sprite(NOTE, w * side + sin(t * 2 * PI.toFloat()) * unit * 4, h * (0.66f - 0.6f * t), unit, (if (i % 2 == 0) c.aoiInk else c.ink).copy(alpha = if (t < 0.7f) 1f else (1f - t) / 0.3f))
            }
            PetState.SLEEP -> for (i in 0 until 3) {
                val t = ((step + i * 12) % 36) / 36f
                sprite(ZED, w * (0.62f + 0.14f * t), h * (0.42f - 0.34f * t), unit, c.ink.copy(alpha = 1f - t))
            }
            else -> {}
        }
    }
}
