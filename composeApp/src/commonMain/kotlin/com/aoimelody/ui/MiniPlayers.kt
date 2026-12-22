package com.aoimelody.ui

import androidx.compose.runtime.State
import com.aoimelody.ui.components.rememberUiPosition
import com.aoimelody.ui.components.rememberArtwork
import com.aoimelody.ui.components.BlurredImage
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import com.aoimelody.ui.components.rememberSpectrum
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.AppController
import com.aoimelody.core.LyricsState
import com.aoimelody.core.Lrc
import com.aoimelody.core.formatTime
import com.aoimelody.ui.components.AoiSlider
import com.aoimelody.ui.components.Baked
import com.aoimelody.ui.components.rememberQuiet
import com.aoimelody.ui.theme.AoiLook
import com.aoimelody.ui.components.Artwork
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.PetSize
import com.aoimelody.ui.components.PetSlot
import com.aoimelody.ui.components.ProgressLine
import com.aoimelody.ui.components.trackTitleStyle
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.LocalAoiFonts
import com.aoimelody.ui.theme.aoiShadow2
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape

/** Plantillas del mini reproductor (Settings.miniPlayerStyle). */
object MiniStyles {
    val names = listOf("Clásico", "Cápsula", "Espectro", "Vinilo", "Polaroid", "Karaoke", "Burbuja")
    val hints = listOf(
        "Portada, controles, volumen y mascota",
        "Píldora compacta; el aro marca el progreso",
        "Una flor de barras que late con la música alrededor de la portada",
        "El disco asoma de su funda al sonar",
        "Foto instantánea con pie escrito a mano",
        "La línea de la letra que suena ahora",
        "Círculo flotante; los controles salen al pasar el ratón",
    )

    /** Tamaño de la ventana para cada plantilla (incluye 6 dp de margen para la sombra). */
    fun size(style: Int, pet: Boolean): DpSize = when (style) {
        1 -> DpSize(384.dp, 84.dp)
        2 -> DpSize(420.dp, 168.dp)
        3 -> DpSize(430.dp, 156.dp)
        4 -> DpSize(236.dp, 340.dp)
        5 -> DpSize(480.dp, 128.dp)
        6 -> DpSize(172.dp, 172.dp)
        else -> DpSize(if (pet) 546.dp else 440.dp, 132.dp)
    }
}

/** Lo que la ventana del mini reproductor ofrece a cada plantilla: arrastrar, abrir la app y cerrar. */
class MiniWindow(
    val dragArea: @Composable (Modifier, @Composable () -> Unit) -> Unit,
    val onExpand: () -> Unit,
    val onClose: () -> Unit,
)

@Composable
internal fun MiniStyleContent(style: Int, w: MiniWindow) {
    when (style) {
        1 -> MiniCapsule(w)
        2 -> MiniSpectrumBloom(w)
        3 -> MiniVinyl(w)
        4 -> MiniPolaroid(w)
        5 -> MiniKaraoke(w)
        6 -> MiniBubble(w)
        else -> MiniClassic(w)
    }
}

// ───────────── Piezas compartidas ─────────────

private val PaperInk = Color(0xFF2B2B3A)

/** El mini se deja abierto mientras se hace otra cosa: 30 cuadros por segundo bastan en su tamaño. */
private const val MINI_FPS = 30

@Composable
private fun DragLayer(w: MiniWindow) = w.dragArea(Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize()) }

@Composable
private fun progressOf(ctl: AppController): Float {
    val position by rememberUiPosition()
    val d = ctl.durationMs
    return if (d > 0) (position.toFloat() / d).coerceIn(0f, 1f) else 0f
}

/** La portada gira solo si suena y el movimiento de la portada está activado. */
private fun spinOn(ctl: AppController) = ctl.isPlaying && ctl.settings.coverMotion

@Composable
private fun WindowButtons(w: MiniWindow, size: Dp = 26.dp, tint: Color? = null) {
    IconBtn(Icons.Rounded.OpenInFull, w.onExpand, size = size, iconSize = size * 0.54f, tint = tint, description = "Abrir ventana completa")
    IconBtn(Icons.Rounded.Close, w.onClose, size = size, iconSize = size * 0.62f, tint = tint, description = "Cerrar mini reproductor")
}

@Composable
private fun Transport(play: Dp = 36.dp, btn: Dp = 30.dp, tint: Color? = null) {
    val ctl = LocalController.current
    val has = ctl.current != null
    IconBtn(Icons.Rounded.SkipPrevious, { ctl.previous() }, enabled = has, size = btn, iconSize = btn * 0.64f, tint = tint, description = "Anterior")
    PlayButton(play)
    IconBtn(Icons.Rounded.SkipNext, { ctl.next() }, enabled = has, size = btn, iconSize = btn * 0.64f, tint = tint, description = "Siguiente")
}

/** Caja de vidrio con sombra; la zona de arrastre queda debajo del contenido. */
@Composable
private fun GlassShell(w: MiniWindow, shape: androidx.compose.ui.graphics.Shape, clip: Boolean = false, content: @Composable () -> Unit) {
    val c = LocalAoi.current
    Baked(c, shape, AoiLook.shadow, modifier = Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().padding(6.dp)
                .aoiShadow2(shape, c.dark)
                .clip(shape)
                .background(c.glassFill)
                .border(1.dp, c.glassBorder, shape),
        )
    }
    // Solo se recorta el contenido que llega hasta el borde
    Box(Modifier.fillMaxSize().padding(6.dp).then(if (clip) Modifier.clip(shape) else Modifier)) {
        DragLayer(w)
        content()
    }
}

@Composable
private fun SeekRow(modifier: Modifier = Modifier, color: Color? = null) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val dur = ctl.durationMs
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        val time = AoiText.caption.copy(fontSize = 10.sp, color = color ?: c.inkMuted)
        Text(formatTime(rememberUiPosition().value), style = time)
        Spacer(Modifier.width(AoiSpace.s2))
        AoiSlider(progressOf(ctl), Modifier.weight(1f), live = false, trackHeight = 3.dp) { if (dur > 0) ctl.seek((it * dur).toLong()) }
        Spacer(Modifier.width(AoiSpace.s2))
        Text(formatTime(dur), style = time)
    }
}

// ───────────── 0 · Clásico ─────────────

@Composable
private fun MiniClassic(w: MiniWindow) {
    val ctl = LocalController.current
    val t = ctl.current
    GlassShell(w, RoundedCornerShape(AoiRadius.lg)) {
        Row(Modifier.fillMaxSize().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            // Radio concéntrico: 16 − 10 → radius-xs
            Artwork(t?.artPath, t?.albumKey ?: "x", Modifier.size(96.dp), RoundedCornerShape(AoiRadius.xs), sizePx = 200)
            Spacer(Modifier.width(AoiSpace.s3))
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f).padding(top = 2.dp)) {
                        Text(t?.title ?: "AoiMelody", style = trackTitleStyle(t?.title ?: "").copy(fontSize = 15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(t?.artistName ?: "Nada sonando", style = AoiText.meta.copy(fontSize = 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    WindowButtons(w)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Transport(38.dp, 32.dp)
                    Spacer(Modifier.weight(1f))
                    MiniVolume()
                }
                SeekRow()
            }
            if (ctl.petVisible) {
                Spacer(Modifier.width(10.dp))
                PetSlot(PetSize.Small, Modifier.size(PetSize.Small)) {}
            }
        }
    }
}

// ───────────── 1 · Cápsula ─────────────

@Composable
private fun MiniCapsule(w: MiniWindow) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val t = ctl.current
    GlassShell(w, androidx.compose.foundation.shape.RoundedCornerShape(percent = 50)) {
        Row(Modifier.fillMaxSize().padding(start = 6.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            val p = progressOf(ctl)
            val angle = rememberSpin(spinOn(ctl), 24f, MINI_FPS)
            Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val sw = 3.dp.toPx()
                    val inset = Offset(sw / 2, sw / 2)
                    val arc = Size(size.width - sw, size.height - sw)
                    drawArc(c.line, 0f, 360f, false, inset, arc, style = Stroke(sw))
                    drawArc(c.aoi, -90f, 360f * p, false, inset, arc, style = Stroke(sw, cap = StrokeCap.Round))
                }
                Artwork(t?.artPath, t?.albumKey ?: "x", Modifier.size(50.dp), CircleShape, sizePx = 160, iconSize = 18.dp, spin = angle)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(t?.title ?: "AoiMelody", style = trackTitleStyle(t?.title ?: "").copy(fontSize = 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(t?.artistName ?: "Nada sonando", style = AoiText.meta.copy(fontSize = 11.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(6.dp))
            Transport(36.dp, 28.dp)
            Spacer(Modifier.width(4.dp))
            Column { WindowButtons(w, 24.dp) }
        }
    }
}

// ───────────── 2 · Espectro ─────────────

private val Sakura = Color(0xFFFF7EB6)
private val Sky = Color(0xFF6FE3FF)

/** Color del arco iris del tema: cielo → acento → sakura según la posición [f] (0..1). */
private fun bloomColor(accent: Color, f: Float): Color =
    if (f < 0.5f) lerp(Sky, accent, f * 2f) else lerp(accent, Sakura, (f - 0.5f) * 2f)

@Composable
private fun MiniSpectrumBloom(w: MiniWindow) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val t = ctl.current
    val data = rememberSpectrum(48, ctl.isPlaying, fps = 24)
    val motion = ctl.settings.coverMotion
    // La portada gira en los mismos cuadros que las barras: con un reloj propio se redibujaba casi el doble
    val angle = remember(data, motion) {
        object : State<Float> {
            override val value: Float get() = if (motion && !AoiLook.reduceMotion && data.frame >= 0) (data.time * 12f) % 360f else 0f
        }
    }
    GlassShell(w, RoundedCornerShape(AoiRadius.lg)) {
        Row(Modifier.fillMaxSize().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            // Flor radial: 96 pétalos (espectro en espejo) alrededor de la portada
            Box(Modifier.size(144.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    data.frame // redibuja cada frame
                    val ctr = center
                    val maxR = size.minDimension / 2
                    val inner = maxR * 0.5f
                    val room = maxR - inner - 6f
                    drawCircle(
                        Brush.radialGradient(listOf(c.aoi.copy(alpha = 0.18f + 0.4f * data.bass), Color.Transparent), ctr, maxR),
                        maxR, ctr,
                    )
                    val n = data.bands * 2
                    val spin = if (motion) data.time * 9f else 0f
                    val stroke = 2.6.dp.toPx()
                    for (k in 0 until n) {
                        val i = if (k < data.bands) k else n - 1 - k
                        val v = data.shown[i].coerceIn(0f, 1f)
                        val rad = ((k.toFloat() / n) * 360f + spin - 90f) * (PI.toFloat() / 180f)
                        val dir = Offset(cos(rad), sin(rad))
                        val col = bloomColor(c.aoi, k.toFloat() / n)
                        val start = inner + 4f
                        val len = room * 0.08f + room * 0.92f * v
                        drawLine(col.copy(alpha = 0.5f + 0.5f * v), ctr + dir * start, ctr + dir * (start + len), strokeWidth = stroke, cap = StrokeCap.Round)
                        val pk = (room * 0.08f + room * 0.92f * data.peaks[i].coerceIn(0f, 1f) + 4f).coerceAtMost(room + 2f)
                        drawCircle(col, 1.4.dp.toPx(), ctr + dir * (start + pk))
                    }
                }
                Artwork(
                    t?.artPath, t?.albumKey ?: "x",
                    Modifier.size(70.dp).graphicsLayer {
                        data.frame
                        val s = 1f + data.bass * 0.1f
                        scaleX = s; scaleY = s
                    },
                    CircleShape, sizePx = 160, iconSize = 22.dp, spin = angle,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f).fillMaxHeight().padding(vertical = 4.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f).padding(top = 2.dp)) {
                        Text(t?.title ?: "AoiMelody", style = trackTitleStyle(t?.title ?: "").copy(fontSize = 15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(t?.artistName ?: "Nada sonando", style = AoiText.meta.copy(fontSize = 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    WindowButtons(w)
                }
                Row(verticalAlignment = Alignment.CenterVertically) { Transport(38.dp, 32.dp) }
                // Onda en espejo con los mismos colores
                Canvas(Modifier.fillMaxWidth().height(22.dp)) {
                    data.frame
                    val bw = size.width / data.bands
                    val mid = size.height / 2
                    for (i in 0 until data.bands) {
                        val v = data.shown[i].coerceIn(0f, 1f)
                        val hh = (mid * (0.08f + 0.92f * v)).coerceAtLeast(1f)
                        val x = i * bw + bw / 2
                        drawLine(bloomColor(c.aoi, i.toFloat() / data.bands).copy(alpha = 0.85f), Offset(x, mid - hh), Offset(x, mid + hh), strokeWidth = bw * 0.55f, cap = StrokeCap.Round)
                    }
                }
                SeekRow()
            }
        }
    }
}

// ───────────── 3 · Vinilo ─────────────

@Composable
private fun MiniVinyl(w: MiniWindow) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val t = ctl.current
    val angle by rememberSpin(spinOn(ctl), 40f, MINI_FPS)
    val out by animateFloatAsState(if (ctl.isPlaying) 1f else 0.3f, tween(700))
    GlassShell(w, RoundedCornerShape(AoiRadius.lg)) {
        Row(Modifier.fillMaxSize().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(186.dp).fillMaxHeight()) {
                // El disco sale de la funda al sonar
                Box(
                    Modifier.size(110.dp).align(Alignment.CenterStart).offset(x = 8.dp + 66.dp * out)
                        .graphicsLayer { rotationZ = angle },
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2
                        drawCircle(Color(0xFF15151B), r)
                        for (k in 1..6) drawCircle(Color.White.copy(alpha = 0.06f), r * (0.46f + k * 0.08f), style = Stroke(1f))
                        drawArc(Color.White.copy(alpha = 0.08f), -60f, 50f, true)
                    }
                    Artwork(t?.artPath, t?.albumKey ?: "x", Modifier.size(38.dp).align(Alignment.Center), CircleShape, sizePx = 96, iconSize = 12.dp)
                    Box(Modifier.size(5.dp).align(Alignment.Center).clip(CircleShape).background(Color(0xFF15151B)))
                }
                val sleeve = RoundedCornerShape(AoiRadius.xs)
                Artwork(
                    t?.artPath, t?.albumKey ?: "x",
                    Modifier.size(118.dp).align(Alignment.CenterStart).aoiShadow2(sleeve, c.dark),
                    sleeve, sizePx = 240,
                )
            }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f).padding(top = 2.dp)) {
                        Text(t?.title ?: "AoiMelody", style = trackTitleStyle(t?.title ?: "").copy(fontSize = 15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(t?.artistName ?: "Nada sonando", style = AoiText.meta.copy(fontSize = 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    WindowButtons(w)
                }
                Row(verticalAlignment = Alignment.CenterVertically) { Transport(38.dp, 32.dp) }
                SeekRow()
            }
        }
    }
}

// ───────────── 4 · Polaroid ─────────────

@Composable
private fun MiniPolaroid(w: MiniWindow) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    val t = ctl.current
    Box(Modifier.fillMaxSize().padding(6.dp)) {
        val frame = RoundedCornerShape(AoiRadius.xs)
        Box(
            Modifier.fillMaxSize().padding(top = 8.dp)
                .aoiShadow2(frame, c.dark).clip(frame).background(Color(0xFFFBFAF7)),
        ) {
            DragLayer(w)
            Column(Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                    Artwork(t?.artPath, t?.albumKey ?: "x", Modifier.fillMaxSize(), RectangleShape, sizePx = 420, iconSize = 48.dp)
                    Row(
                        Modifier.align(Alignment.TopEnd).padding(6.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(percent = 50))
                            .background(Color.Black.copy(alpha = 0.38f)),
                    ) { WindowButtons(w, 24.dp, Color.White) }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    t?.title ?: "AoiMelody", fontFamily = fonts.script, fontSize = 19.sp, color = PaperInk,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    t?.artistName ?: "Nada sonando", fontSize = 11.sp, color = PaperInk.copy(alpha = 0.6f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.weight(1f))
                ProgressLine(progressOf(ctl), Modifier.fillMaxWidth(), 3.dp)
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Transport(34.dp, 28.dp, PaperInk)
                }
            }
        }
        // Cinta adhesiva
        Box(
            Modifier.align(Alignment.TopCenter).width(74.dp).height(20.dp)
                .rotate(-4f).background(c.aoi.copy(alpha = 0.38f)),
        )
    }
}

// ───────────── 5 · Karaoke ─────────────

@Composable
private fun MiniKaraoke(w: MiniWindow) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val t = ctl.current
    val synced = ctl.lyrics as? LyricsState.Synced
    val lineIndex by rememberQuiet(synced) { if (synced != null) Lrc.currentIndex(synced.lines, ctl.positionMs + 250) else -1 }
    val (line, next) = when (val l = ctl.lyrics) {
        is LyricsState.Synced -> {
            val i = lineIndex
            val cur = l.lines.getOrNull(i)?.text?.takeIf { it.isNotBlank() } ?: "♪"
            cur to (l.lines.getOrNull(i + 1)?.text ?: "")
        }
        is LyricsState.Plain -> (t?.title ?: "AoiMelody") to "La letra de esta canción no está sincronizada"
        else -> (t?.title ?: "AoiMelody") to if (t == null) "Nada sonando" else "Sin letra para esta canción"
    }
    GlassShell(w, RoundedCornerShape(AoiRadius.lg), clip = true) {
        rememberArtwork(t?.artPath, 160)?.let { BlurredImage(it, 28.dp, Modifier.fillMaxSize(), 0.32f) }
        DragLayer(w)
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Artwork(t?.artPath, t?.albumKey ?: "x", Modifier.size(20.dp), CircleShape, sizePx = 64, iconSize = 10.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        listOfNotNull(t?.title, t?.artistName).joinToString(" · ").ifBlank { "AoiMelody" },
                        style = AoiText.caption.copy(fontSize = 11.sp, color = c.inkMuted), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.weight(1f))
                Crossfade(line, animationSpec = tween(220)) { text ->
                    Text(
                        text, style = trackTitleStyle(text).copy(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = c.ink),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(next, style = trackTitleStyle(next).copy(fontSize = 12.sp, color = c.inkMuted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.weight(1f))
                ProgressLine(progressOf(ctl), Modifier.fillMaxWidth(), 3.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Row { WindowButtons(w, 22.dp) }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) { Transport(40.dp, 30.dp) }
            }
        }
    }
}

// ───────────── 6 · Burbuja ─────────────

@Composable
private fun MiniBubble(w: MiniWindow) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val t = ctl.current
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val angle = rememberSpin(spinOn(ctl), 14f, 12)
    val p = progressOf(ctl)
    Baked(c, AoiLook.shadow, modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().padding(6.dp).aoiShadow2(CircleShape, c.dark).clip(CircleShape).background(c.glassFill))
    }
    Box(Modifier.fillMaxSize().padding(6.dp).hoverable(src)) {
        Artwork(t?.artPath, t?.albumKey ?: "x", Modifier.fillMaxSize(), CircleShape, sizePx = 320, iconSize = 40.dp, spin = angle)
        DragLayer(w)
        Canvas(Modifier.fillMaxSize()) {
            val sw = 4.dp.toPx()
            val inset = Offset(sw / 2 + 2f, sw / 2 + 2f)
            val arc = Size(size.width - sw - 4f, size.height - sw - 4f)
            drawArc(Color.White.copy(alpha = 0.28f), 0f, 360f, false, inset, arc, style = Stroke(sw))
            drawArc(c.aoi, -90f, 360f * p, false, inset, arc, style = Stroke(sw, cap = StrokeCap.Round))
        }
        val shown by animateFloatAsState(if (hovered || t == null) 1f else 0f, tween(180))
        if (shown > 0.01f) Box(Modifier.fillMaxSize().alpha(shown).background(Color.Black.copy(alpha = 0.46f), CircleShape)) {
            Row(Modifier.align(Alignment.TopCenter).padding(top = 16.dp)) { WindowButtons(w, 22.dp, Color.White) }
            Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) { Transport(40.dp, 30.dp, Color.White) }
            Text(
                t?.title ?: "AoiMelody", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp).widthIn(max = 110.dp),
            )
        }
    }
}
