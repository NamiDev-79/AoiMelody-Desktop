package com.aoimelody.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape

/** Color en tono (0–360), saturación y brillo (0–1). */
data class Hsv(val h: Float, val s: Float, val v: Float) {
    val color: Color get() = Color.hsv(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))
    val hex: String get() = "#" + (color.toArgb() and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')

    companion object {
        fun of(c: Color): Hsv {
            val max = maxOf(c.red, c.green, c.blue)
            val d = max - minOf(c.red, c.green, c.blue)
            val h = when {
                d <= 0f -> 0f
                max == c.red -> 60f * (((c.green - c.blue) / d + 6f) % 6f)
                max == c.green -> 60f * ((c.blue - c.red) / d + 2f)
                else -> 60f * ((c.red - c.green) / d + 4f)
            }
            return Hsv(h, if (max <= 0f) 0f else d / max, max)
        }

        /** «#RRGGBB» o «RRGGBB»; null si no es un color. */
        fun parse(text: String): Hsv? {
            val t = text.trim().removePrefix("#")
            if (t.length != 6 || !t.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
            return of(Color(0xFF000000 or t.toLong(16)))
        }
    }
}

private val accentSwatches = listOf("#03A9F4", "#7C6CF6", "#FF7EB6", "#F4511E", "#F6A821", "#2FBF71", "#1FC8E3", "#9AA7C7").mapNotNull(Hsv::parse)

/**
 * Selector de color en cuadro: saturación en horizontal, brillo en vertical y el tono en la franja de al lado.
 * [onChange] cambia el color de toda la app, así que durante el arrastre solo se mueve la muestra y se aplica al soltar.
 */
@Composable
fun SquareColorPicker(value: Hsv, onChange: (Hsv) -> Unit, onReset: (() -> Unit)?) {
    val c = LocalAoi.current
    var drag by remember { mutableStateOf<Hsv?>(null) }
    val shown = drag ?: value
    val current by rememberUpdatedState(shown)
    val commit by rememberUpdatedState(onChange)
    // Lo que se escribe se conserva mientras no sea un color completo
    var typed by remember(value) { mutableStateOf<String?>(null) }
    val shape = RoundedCornerShape(AoiRadius.sm)

    Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s4), verticalAlignment = Alignment.Top) {
        Canvas(
            Modifier.size(232.dp, 176.dp).clip(shape).border(1.dp, c.line, shape).handCursor()
                .semantics { contentDescription = "Saturación y brillo" }
                .dragPoint({ x, y -> drag = current.copy(s = x, v = 1f - y) }) { drag?.let(commit); drag = null },
        ) {
            drawRect(Color.hsv(shown.h.coerceIn(0f, 360f), 1f, 1f))
            drawRect(Brush.horizontalGradient(listOf(Color.White, Color.Transparent)))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            val r = 8.dp.toPx()
            val at = Offset((shown.s * size.width).coerceIn(r, size.width - r), ((1f - shown.v) * size.height).coerceIn(r, size.height - r))
            drawCircle(shown.color, r, at)
            drawCircle(Color.Black.copy(alpha = 0.55f), r + 1.dp.toPx(), at, style = Stroke(1.dp.toPx()))
            drawCircle(Color.White, r, at, style = Stroke(2.dp.toPx()))
        }
        Canvas(
            Modifier.size(24.dp, 176.dp).clip(shape).border(1.dp, c.line, shape).handCursor()
                .semantics { contentDescription = "Tono" }
                .dragPoint({ _, y -> drag = current.copy(h = y * 360f) }) { drag?.let(commit); drag = null },
        ) {
            drawRect(Brush.verticalGradient((0..6).map { Color.hsv(it * 60f, 1f, 1f) }))
            val h = 6.dp.toPx()
            val y = (shown.h / 360f * size.height - h / 2).coerceIn(0f, size.height - h)
            drawRoundRect(Color.White, Offset(1f, y), Size(size.width - 2f, h), CornerRadius(h / 2), style = Stroke(2.dp.toPx()))
        }
        Column(Modifier.width(200.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                Box(Modifier.size(40.dp).clip(shape).background(shown.color).border(1.dp, c.lineStrong, shape))
                AoiTextField(
                    typed ?: shown.hex,
                    { t -> typed = t.take(7); Hsv.parse(t)?.let(commit) },
                    "#03A9F4", Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(AoiSpace.s3))
            accentSwatches.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                    row.forEach { sw ->
                        Box(
                            Modifier.size(32.dp).clip(CircleShape).background(sw.color)
                                .border(if (sw.hex == shown.hex) 2.dp else 1.dp, if (sw.hex == shown.hex) c.ink else c.line, CircleShape)
                                .semantics { contentDescription = "Color ${sw.hex}" }
                                .clickable { onChange(sw) }.handCursor(),
                        )
                    }
                }
                Spacer(Modifier.height(AoiSpace.s2))
            }
            if (onReset != null) GhostButton("Usar el del tema", onReset, small = true)
            else Text("Es el color del tema.", style = AoiText.caption)
        }
    }
}

/** Arrastre dentro del elemento, en coordenadas 0–1. */
private fun Modifier.dragPoint(onMove: (Float, Float) -> Unit, onEnd: () -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        fun at(o: Offset) = onMove((o.x / size.width).coerceIn(0f, 1f), (o.y / size.height).coerceIn(0f, 1f))
        val down = awaitFirstDown()
        at(down.position); down.consume()
        while (true) {
            val ch = awaitPointerEvent().changes.firstOrNull() ?: break
            if (!ch.pressed) break
            at(ch.position); ch.consume()
        }
        onEnd()
    }
}
