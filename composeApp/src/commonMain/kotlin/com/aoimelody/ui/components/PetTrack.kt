package com.aoimelody.ui.components

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import com.aoimelody.core.PET_COLUMNS
import com.aoimelody.core.PET_FRAME
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Cuánto se mueven la cabeza y el cuerpo de la mascota en cada dibujo de su hoja respecto al de reposo [rest],
 * en píxeles de dibujo. Se averigua buscando en cada fotograma el mismo trozo del dibujo de reposo, así que vale
 * para cualquier mascota, también las importadas. Cada fotograma se calcula una sola vez, cuando hace falta.
 */
internal class PetTrack(val sheet: ImageBitmap, val rest: Int) {
    /** Trozo del dibujo de reposo que se busca en los demás: posiciones y colores. */
    private class Patch(val xs: IntArray, val ys: IntArray, val colors: IntArray)

    private val cols = (sheet.width / PET_FRAME).coerceIn(1, PET_COLUMNS)
    private val count = cols * (sheet.height / PET_FRAME).coerceAtLeast(1)
    private val head: Patch
    private val body: Patch
    /** Fila donde acaba la cabeza y empieza el cuerpo. */
    private val neck: Int
    private val heads = arrayOfNulls<IntOffset>(count)
    private val bodies = arrayOfNulls<IntOffset>(count)

    init {
        val px = pixels(rest)
        fun solid(x: Int, y: Int) = px[y * PET_FRAME + x] ushr 24 > 128
        val rows = (0 until PET_FRAME).filter { y -> (0 until PET_FRAME).any { solid(it, y) } }
        val top = rows.firstOrNull() ?: 0
        val bottom = rows.lastOrNull() ?: 0
        val h = bottom - top + 1
        // El centro se toma de lo alto de la cabeza: las colas y las alas lo desviarían
        val crown = (0 until PET_FRAME).filter { x -> (top until top + h / 4).any { solid(x, it) } }
        val cx = if (crown.isEmpty()) PET_FRAME / 2 else (crown.first() + crown.last()) / 2
        neck = top + (h * 0.62f).roundToInt()
        fun patch(from: Int, to: Int, half: Int): Patch {
            val xs = ArrayList<Int>(); val ys = ArrayList<Int>()
            for (y in from until to) for (x in (cx - half).coerceAtLeast(0)..(cx + half).coerceAtMost(PET_FRAME - 1))
                if ((x + y) % 2 == 0 && solid(x, y)) { xs += x; ys += y }
            return Patch(xs.toIntArray(), ys.toIntArray(), IntArray(xs.size) { px[ys[it] * PET_FRAME + xs[it]] })
        }
        head = patch(top + h / 5, neck, (h * 0.32f).roundToInt())
        body = patch(neck, bottom + 1, (h * 0.2f).roundToInt())
    }

    /** Desplazamiento en el fotograma [frame] de lo que en reposo está a la altura [y] (de 0 a 1). */
    fun shift(frame: Int, y: Float): IntOffset {
        if (frame == rest || frame !in 0 until count) return IntOffset.Zero
        val onHead = y * PET_FRAME < neck
        val cache = if (onHead) heads else bodies
        return cache[frame] ?: (if (onHead) find(frame, head, 28, 30) else find(frame, body, 12, 14)).also { cache[frame] = it }
    }

    private fun pixels(frame: Int): IntArray {
        val out = IntArray(PET_FRAME * PET_FRAME)
        val x = frame.coerceIn(0, count - 1) % cols * PET_FRAME
        val y = frame.coerceIn(0, count - 1) / cols * PET_FRAME
        if (x + PET_FRAME <= sheet.width && y + PET_FRAME <= sheet.height) sheet.readPixels(out, x, y, PET_FRAME, PET_FRAME)
        return out
    }

    private fun find(frame: Int, p: Patch, reachX: Int, reachY: Int): IntOffset {
        if (p.xs.isEmpty()) return IntOffset.Zero
        val px = pixels(frame)
        // Si nada se parece lo bastante (otra postura), se queda donde estaba
        var best = p.xs.size * MISS / 2
        var found = IntOffset.Zero
        for (dy in -reachY..reachY) for (dx in -reachX..reachX) {
            // A igual parecido gana el movimiento más corto
            var cost = (abs(dx) + abs(dy)) * p.xs.size / 20
            var i = 0
            while (i < p.xs.size && cost < best) {
                val x = p.xs[i] + dx
                val y = p.ys[i] + dy
                val c = if (x in 0 until PET_FRAME && y in 0 until PET_FRAME) px[y * PET_FRAME + x] else 0
                cost += if (c ushr 24 <= 128) MISS else difference(c, p.colors[i])
                i++
            }
            if (cost < best) { best = cost; found = IntOffset(dx, dy) }
        }
        return found
    }

    private fun difference(a: Int, b: Int): Int =
        (abs((a shr 16 and 255) - (b shr 16 and 255)) + abs((a shr 8 and 255) - (b shr 8 and 255)) + abs((a and 255) - (b and 255))).coerceAtMost(MISS)

    companion object {
        private const val MISS = 200
        private val recent = ArrayDeque<PetTrack>()

        /** El de una hoja ya vista o uno nuevo. Solo desde el hilo de la interfaz. */
        fun of(sheet: ImageBitmap, rest: Int): PetTrack =
            recent.firstOrNull { it.sheet === sheet && it.rest == rest }
                ?: PetTrack(sheet, rest).also { recent.addLast(it); if (recent.size > 3) recent.removeFirst() }
    }
}
