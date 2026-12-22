package com.aoimelody.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.aoimelody.core.LocalPlatform
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.LocalAoiFonts

/** Icono de la app (auriculares con 青), cargado desde los recursos de la plataforma. */
@Composable
fun rememberAppIcon(): Painter {
    val platform = LocalPlatform.current
    return remember(platform) { BitmapPainter(platform.appIcon, filterQuality = FilterQuality.High) }
}

private val BrandAoi = Color(0xFF03A9F4)

/**
 * Isotipo oficial de AoiMelody: audífonos en `ink`, kanji 青 en Stick (#03A9F4)
 * y cinco barras de sonido (#03A9F4) en la versión estándar (`compact = false`).
 */
@Composable
fun AoiIsotipo(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    val density = LocalDensity.current

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.minDimension / 240f
            val strokeW = (if (compact) 11f else 9f) * s
            // Arco de la diadema
            drawArc(
                color = c.ink,
                startAngle = 160f,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = Offset(25.3f * s, 25.3f * s),
                size = Size(189.4f * s, 189.4f * s),
                style = Stroke(width = strokeW, cap = StrokeCap.Butt),
            )
            // Audífono izquierdo
            withTransform({
                rotate(-12f, Offset(34f * s, 160f * s))
            }) {
                drawRoundRect(c.ink, Offset(17f * s, 128f * s), Size(30f * s, 64f * s), CornerRadius(10f * s))
                drawRoundRect(c.ink, Offset(50f * s, 138f * s), Size(9f * s, 44f * s), CornerRadius(4f * s))
            }
            // Audífono derecho (espejo)
            withTransform({
                scale(-1f, 1f, Offset(120f * s, 120f * s))
                rotate(-12f, Offset(34f * s, 160f * s))
            }) {
                drawRoundRect(c.ink, Offset(17f * s, 128f * s), Size(30f * s, 64f * s), CornerRadius(10f * s))
                drawRoundRect(c.ink, Offset(50f * s, 138f * s), Size(9f * s, 44f * s), CornerRadius(4f * s))
            }
            // Cinco barras de sonido en #03A9F4 (solo versión estándar)
            if (!compact) {
                val bars = listOf(
                    86.5f to 199f to 14f,
                    101.5f to 194f to 24f,
                    116.5f to 188f to 36f,
                    131.5f to 194f to 24f,
                    146.5f to 199f to 14f,
                )
                bars.forEach { (pos, h) ->
                    drawRoundRect(
                        color = BrandAoi,
                        topLeft = Offset(pos.first * s, pos.second * s),
                        size = Size(7f * s, h * s),
                        cornerRadius = CornerRadius(3.5f * s),
                    )
                }
            }
        }
        // Kanji 青 centrado en Stick (#03A9F4 fijo de marca)
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val kanjiSp = with(density) { (minWidth.toPx() * (if (compact) 0.52f else 0.44f)).toSp() }
            Text(
                text = "青",
                fontFamily = fonts.glyph,
                fontSize = kanjiSp,
                color = BrandAoi,
            )
        }
    }
}

/** Wordmark oficial AoiMelody en Dancing Script Bold ("Aoi" en aoi-ink, "Melody" en ink). */
@Composable
fun AoiWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 22.sp,
) {
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = c.aoiInk)) { append("Aoi") }
            withStyle(SpanStyle(color = c.ink)) { append("Melody") }
        },
        fontFamily = fonts.script,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        modifier = modifier,
    )
}
