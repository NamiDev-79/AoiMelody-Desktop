package com.aoimelody.ui.components

import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.VertexMode
import androidx.compose.ui.graphics.Vertices
import androidx.compose.ui.graphics.Paint
import com.aoimelody.core.LocalPlatform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.AoiLook
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.sqrt

/** Barra deslizante con degradado, usada para progreso y volumen. */
@Composable
fun AoiSlider(
    value: Float,
    modifier: Modifier = Modifier,
    live: Boolean = true,
    trackHeight: Dp = 4.dp,
    onChange: (Float) -> Unit,
) {
    val c = LocalAoi.current
    var dragValue by remember { mutableStateOf<Float?>(null) }
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val cb by rememberUpdatedState(onChange)
    val liveState by rememberUpdatedState(live)
    val grow by animateFloatAsState(if (hovered || dragValue != null) 1.6f else 1f, tween(160))
    val shown = (dragValue ?: value).coerceIn(0f, 1f)
    Canvas(
        modifier
            .height(18.dp)
            .hoverable(src)
            .handCursor()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var v = (down.position.x / size.width).coerceIn(0f, 1f)
                    dragValue = v
                    if (liveState) cb(v)
                    down.consume()
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull() ?: break
                        if (!ch.pressed) break
                        v = (ch.position.x / size.width).coerceIn(0f, 1f)
                        dragValue = v
                        if (liveState) cb(v)
                        ch.consume()
                    }
                    if (!liveState) cb(v)
                    dragValue = null
                }
            },
    ) {
        val h = trackHeight.toPx() * grow
        val y = (size.height - h) / 2
        drawRoundRect(c.surfaceSunken, Offset(0f, y), Size(size.width, h), CornerRadius(h / 2))
        val w = size.width * shown
        if (w > 0f) drawRoundRect(c.aoiInk, Offset(0f, y), Size(w, h), CornerRadius(h / 2))
        if (hovered || dragValue != null) {
            drawCircle(c.surfaceRaised, radius = 6.dp.toPx(), center = Offset(w, size.height / 2))
            drawCircle(c.aoiInk, radius = 6.dp.toPx(), center = Offset(w, size.height / 2), style = Stroke(2.dp.toPx()))
        }
    }
}

/** Capa reutilizable de imagen de fondo personalizada con opacidad, desenfoque, tinte y velo. */
@Composable
fun CustomBackgroundLayer(
    path: String,
    opacity: Float,
    blurDp: Float,
    dim: Float,
    tint: Float,
    scaleMode: Int,
    maxSizePx: Int = 1920,
) {
    val c = LocalAoi.current
    val bmp = rememberArtwork(path, maxSizePx) ?: return
    val scale = if (scaleMode == 1) ContentScale.Fit else ContentScale.Crop
    Box(Modifier.fillMaxSize()) {
        if (blurDp > 0.5f) BlurredImage(bmp, blurDp.dp, Modifier.fillMaxSize(), opacity.coerceIn(0.05f, 1f), fit = scaleMode == 1)
        else Image(bmp, null, Modifier.fillMaxSize().alpha(opacity.coerceIn(0.05f, 1f)), contentScale = scale)
        if (tint > 0f) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(c.aoi.copy(alpha = (tint * 0.45f).coerceIn(0f, 0.7f)))
            }
        }
        if (dim > 0f) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(c.surfaceBase.copy(alpha = dim.coerceIn(0f, 0.9f)))
            }
        }
    }
}

/**
 * Fondo de la app: `surface` con manchas de acuarela (aoi-cyan, aoi, aoi-azure) que flotan despacio.
 * Opcionalmente, imagen personalizada o carátula difuminada debajo. Las manchas son fondo: no marcan nada.
 */
@Composable
fun AppBackground(
    artPath: String?,
    artBackdrop: Boolean,
    animated: Boolean,
    @Suppress("UNUSED_PARAMETER") sakura: Boolean,
    @Suppress("UNUSED_PARAMETER") petals: Int,
    customBgPath: String = "",
    customBgOpacity: Float = 0.35f,
    customBgBlur: Float = 18f,
    customBgDim: Float = 0.40f,
    customBgTint: Float = 0.15f,
    customBgScale: Int = 0,
) {
    val c = LocalAoi.current
    // Un fondo que no se mueve se mezcla una sola vez; en modo fluido la deriva (un píxel por segundo) se detiene
    val moving = animated && !AoiLook.economy
    val drifts = moving && !AoiLook.reduceMotion && c.washOpacity * AoiLook.wash > 0f
    Frozen(
        !drifts, c, artPath, artBackdrop, AoiLook.wash, AoiLook.washStyle,
        customBgPath, customBgOpacity, customBgBlur, customBgDim, customBgTint, customBgScale, modifier = Modifier.fillMaxSize(),
    ) {
        Canvas(Modifier.fillMaxSize()) { drawRect(c.surfaceBase) }
        if (customBgPath.isNotBlank()) {
            CustomBackgroundLayer(customBgPath, customBgOpacity, customBgBlur, customBgDim, customBgTint, customBgScale)
        } else if (artBackdrop && artPath != null) {
            val bmp = rememberArtwork(artPath, 256)
            if (bmp != null) {
                BlurredImage(bmp, 90.dp, Modifier.fillMaxSize(), if (c.dark) 0.16f else 0.12f)
            }
        }
        WatercolorLayer(moving)
    }
}

/** Una mancha: elipse de borde irregular (semilla propia) que deriva con `transform`. */
private class Stain(
    val cx: Float, val cy: Float, val rx: Float, val ry: Float,
    val seed: Int, val periodMs: Int, val dx: Float, val dy: Float, val rot: Float, val scale: Float,
) {
    /** Contorno en espacio unitario, calculado una sola vez. */
    val path: Path = Path().apply {
        val r = Random(seed)
        val p1 = r.nextFloat() * 6.28f
        val p2 = r.nextFloat() * 6.28f
        val p3 = r.nextFloat() * 6.28f
        val steps = 120
        for (i in 0..steps) {
            val a = i / steps.toFloat() * 2f * PI.toFloat()
            val rad = 1f + 0.09f * sin(3 * a + p1) + 0.05f * sin(5 * a + p2) + 0.03f * sin(11 * a + p3)
            val x = cos(a) * rad
            val y = sin(a) * rad
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

/**
 * Capa de acuarela: dos a cuatro manchas grandes, parcialmente fuera del borde.
 * Mezcla `multiply` en claro y `screen` en oscuro con `wash-opacity`; borde más oscuro que el centro.
 * Deriva de 48 a 62 s por ciclo; quieta si `animated` es falso.
 */
@Composable
fun WatercolorLayer(animated: Boolean, modifier: Modifier = Modifier) {
    val c = LocalAoi.current
    val stains = remember {
        listOf(
            Stain(0.10f, 0.14f, 0.40f, 0.34f, seed = 7, periodMs = 48_000, dx = 28f, dy = 18f, rot = 6f, scale = 1.06f),
            Stain(0.94f, 0.80f, 0.42f, 0.36f, seed = 13, periodMs = 62_000, dx = -24f, dy = -14f, rot = -5f, scale = 0.96f),
            Stain(0.52f, 1.04f, 0.30f, 0.24f, seed = 29, periodMs = 55_000, dx = 16f, dy = -22f, rot = 4f, scale = 1.04f),
        )
    }
    val colors = listOf(c.aoiCyan, c.aoiAzure, c.aoi)
    // La deriva avanza cerca de un píxel por segundo: con 4 cuadros cada paso es de una fracción de píxel
    val moving = animated && !AoiLook.reduceMotion
    val clock = rememberLoopMillis(moving && c.washOpacity * AoiLook.wash > 0f, 4)
    val platform = LocalPlatform.current
    val blend = if (c.dark) BlendMode.Screen else BlendMode.Multiply
    val wash = (c.washOpacity * AoiLook.wash).coerceIn(0f, 1f)
    if (wash <= 0f) return
    val style = AoiLook.washStyle
    if (style != WashStyles.CLASSIC) {
        // Las manchas realistas se pintan una vez en segundo plano y luego solo se desplazan
        val bitmaps by produceState<List<ImageBitmap>?>(null, style, colors, c.dark) {
            value = withContext(Dispatchers.Default) {
                stains.mapIndexed { i, st -> platform.freezeImage(shrink(renderWatercolor(style, washPalette(style, i, colors, c.dark), st.seed), WC_STORED)) }
            }
        }
        FrozenDependency(bitmaps)
        val bmps = bitmaps ?: return
        Canvas(modifier.fillMaxSize()) {
            val unit = size.width
            stains.forEachIndexed { i, st ->
                val ph = if (moving) pingPong(clock.longValue, st.periodMs) else 0f
                val side = (st.rx * unit * 0.85f / WC_R).toInt().coerceAtLeast(1)
                val aspect = st.ry / st.rx
                val ox = st.dx.dp.toPx() * ph
                val oy = st.dy.dp.toPx() * ph
                withTransform({
                    translate(st.cx * size.width + ox, st.cy * size.height + oy)
                    rotate(st.rot * ph + i * 37f, Offset.Zero)
                    val k = 1f + (st.scale - 1f) * ph
                    scale(k, k * (0.75f + aspect * 0.25f), Offset.Zero)
                }) {
                    drawImage(bmps[i], dstOffset = IntOffset(-side / 2, -side / 2), dstSize = IntSize(side, side), alpha = (wash * 1.6f).coerceAtMost(1f), blendMode = blend)
                }
            }
        }
        return
    }
    // Cada mancha se pinta una vez y luego solo se desplaza: moverla como curva la rasterizaba entera en cada cuadro
    val baked = remember(colors) { BakedStains() }
    Box(modifier.fillMaxSize().drawBehind {
        val unit = size.width
        val bmps = baked.at(unit) { u -> stains.mapIndexed { i, st -> platform.freezeImage(bakeStain(st, colors[i], u)) } }
        stains.forEachIndexed { i, st ->
            val ph = if (moving) pingPong(clock.longValue, st.periodMs) else 0f
            val w = (st.rx * unit * STAIN_BOX).toInt()
            val h = (st.ry * unit * STAIN_BOX).toInt()
            val ox = st.dx.dp.toPx() * ph
            val oy = st.dy.dp.toPx() * ph
            withTransform({
                translate(st.cx * size.width + ox, st.cy * size.height + oy)
                rotate(st.rot * ph, Offset.Zero)
                val k = 1f + (st.scale - 1f) * ph
                scale(k, k, Offset.Zero)
            }) {
                drawImage(bmps[i], dstOffset = IntOffset(-w / 2, -h / 2), dstSize = IntSize(w, h), alpha = wash, blendMode = blend)
            }
        }
    })
}

private fun shrink(img: ImageBitmap, side: Int): ImageBitmap {
    val out = ImageBitmap(side, side)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(out), Size(side.toFloat(), side.toFloat())) {
        drawImage(img, dstSize = IntSize(side, side), filterQuality = FilterQuality.High)
    }
    return out
}

/** Lado de la imagen de una mancha en radios (la curva se sale un poco del óvalo). */
private const val STAIN_BOX = 2.6f

private class BakedStains {
    private var unit = 0
    private var images: List<ImageBitmap> = emptyList()

    /** Manchas para un ancho de [width] px, a escala reducida (son difusas) y en escalones de 256 para no repintarlas al redimensionar. */
    fun at(width: Float, paint: (Float) -> List<ImageBitmap>): List<ImageBitmap> {
        val u = ((width / 256f).roundToInt() * 256).coerceAtLeast(256)
        if (u != unit) { images = paint(u * 0.4f); unit = u }
        return images
    }
}

private fun bakeStain(st: Stain, col: Color, unit: Float): ImageBitmap {
    val rx = st.rx * unit
    val ry = st.ry * unit
    val img = ImageBitmap((rx * STAIN_BOX).toInt().coerceAtLeast(1), (ry * STAIN_BOX).toInt().coerceAtLeast(1))
    val brush = Brush.radialGradient(
        0f to col.copy(alpha = 0.50f),
        0.55f to col.copy(alpha = 0.62f),
        0.78f to col.copy(alpha = 0.86f),
        0.92f to col.copy(alpha = 1f),
        1f to col.copy(alpha = 0.7f),
        center = Offset.Zero,
        radius = 1.18f,
    )
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(img), Size(img.width.toFloat(), img.height.toFloat())) {
        withTransform({ translate(img.width / 2f, img.height / 2f); scale(rx, ry, Offset.Zero) }) { drawPath(st.path, brush) }
    }
    return img
}

/** Estilos del visualizador (Settings.visualizerStyle). */
object VisualizerStyles {
    val names = listOf("Barras", "Espejo", "Circular", "Onda", "Picos", "LED", "Montañas", "Línea", "Ninguno")
    const val CIRCULAR = 2
    const val NONE = 8
}

/** Espectro suavizado compartido: un solo análisis por frame para todo lo que se dibuja con él. */
class SpectrumData(val bands: Int) {
    val shown = FloatArray(bands)
    val peaks = FloatArray(bands)
    var time = 0f
    /** Graves suavizados (0..1): para latidos y halos. */
    var bass = 0f
    /** Nivel medio suavizado (0..1). */
    var level = 0f
    /** Cambia cada frame: leerlo en una fase de dibujo la redibuja sin recomponer. */
    var frame by mutableLongStateOf(0L)

    /** Un paso de 1/60 s hacia los valores medidos: sube rápido y cae despacio. */
    fun step(raw: FloatArray) {
        var lo = 0f
        var all = 0f
        val loN = max(1, bands / 8)
        for (i in 0 until bands) {
            val target = raw[i]
            val v = if (target > shown[i]) shown[i] + (target - shown[i]) * 0.55f else shown[i] * 0.9f + target * 0.1f
            shown[i] = v
            peaks[i] = if (v >= peaks[i]) v else max(v, peaks[i] - 0.012f)
            all += v
            if (i < loN) lo += v
        }
        bass = bass * 0.8f + (lo / loN) * 0.2f
        level = level * 0.85f + (all / bands) * 0.15f
    }
}

@Composable
fun rememberSpectrum(bands: Int, playing: Boolean, needed: Boolean = true, fps: Int = 60): SpectrumData {
    val ctl = LocalController.current
    val data = remember(bands) { SpectrumData(bands) }
    val raw = remember(bands) { FloatArray(bands) }
    // El bucle vive mientras exista el composable: leer siempre el valor actual de `playing`.
    val isPlaying by rememberUpdatedState(playing)
    val active = LocalUiActive.current
    LaunchedEffect(data, needed, active, fps) {
        if (!needed) return@LaunchedEffect
        var last = 0L
        // En pausa las barras caen a cero y el bucle se duerme hasta que vuelva a sonar
        var settled = false
        animationLoop(fps, { active() && (isPlaying || !settled) }) { now ->
            if (isPlaying) ctl.audio.spectrum(raw) else raw.fill(0f)
            val dt = frameDelta(now, last)
            // El suavizado avanza en pasos de 1/60 s: las barras caen igual de rápido con menos cuadros
            repeat((dt * 60f).roundToInt().coerceIn(1, 8)) { data.step(raw) }
            data.time += dt
            last = now
            settled = !isPlaying && data.level < 0.0005f && data.bass < 0.0005f && data.peaks.all { it < 0.001f }
            data.frame++
        }
    }
    return data
}

/** Visualizador del espectro en tiempo real a partir del motor de audio. */
@Composable
fun SpectrumVisualizer(
    style: Int,
    modifier: Modifier = Modifier,
    bands: Int = 48,
    playing: Boolean,
    fps: Int = 60,
) {
    SpectrumCanvas(style, rememberSpectrum(bands, playing, fps = fps), modifier)
}

/** Dibuja [data] con el estilo [style] (ver [VisualizerStyles]). */
@Composable
fun SpectrumCanvas(style: Int, data: SpectrumData, modifier: Modifier = Modifier) {
    val c = LocalAoi.current
    if (style == VisualizerStyles.NONE) return
    Canvas(modifier) {
        if (data.frame < 0) return@Canvas
        val bands = data.bands
        val shown = data.shown
        val brush = Brush.verticalGradient(listOf(c.secondary, c.primary), 0f, size.height)
        when (style) {
            1 -> { // espejo
                val gap = size.width / bands
                val bw = gap * 0.62f
                val mid = size.height / 2
                for (i in 0 until bands) {
                    val bh = max(2f, shown[i] * size.height * 0.48f)
                    drawRoundRect(brush, Offset(i * gap + (gap - bw) / 2, mid - bh), Size(bw, bh * 2), CornerRadius(bw / 2))
                }
            }
            2 -> { // circular
                val cx = size.width / 2
                val cy = size.height / 2
                val r0 = min(size.width, size.height) * 0.28f
                val maxLen = min(size.width, size.height) * 0.2f
                val n = bands * 2
                for (k in 0 until n) {
                    val i = if (k < bands) k else n - 1 - k
                    val ang = (k.toFloat() / n) * 2f * PI.toFloat() + data.time * 0.15f
                    val len = 3f + shown[i] * maxLen
                    val col = lerpColor(c.primary, c.secondary, k.toFloat() / n)
                    drawLine(
                        col, Offset(cx + cos(ang) * r0, cy + sin(ang) * r0), Offset(cx + cos(ang) * (r0 + len), cy + sin(ang) * (r0 + len)),
                        strokeWidth = 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    )
                }
                drawCircle(Brush.radialGradient(listOf(c.primary.copy(alpha = 0.25f), Color.Transparent), Offset(cx, cy), r0), r0, Offset(cx, cy))
            }
            3 -> { // onda
                val curve = smoothCurve(FloatArray(bands) { size.height - shown[it] * size.height * 0.9f - 2f }, size.width)
                drawMesh {
                    fillBelow(curve, size.height, c.secondary.copy(alpha = 0.75f), c.primary.copy(alpha = 0.08f))
                    stroke(curve, 2.dp.toPx()) { c.secondary }
                }
            }
            4 -> { // picos: barras finas con un tope que cae despacio
                val gap = size.width / bands
                val bw = gap * 0.42f
                val base = size.height
                val cap = 3.dp.toPx()
                for (i in 0 until bands) {
                    val x = i * gap + (gap - bw) / 2
                    val bh = max(2f, shown[i] * (base - cap * 3))
                    drawRoundRect(brush, Offset(x, base - bh), Size(bw, bh), CornerRadius(bw / 2))
                    val py = base - data.peaks[i] * (base - cap * 3) - cap * 2
                    drawRoundRect(c.aoiInk, Offset(x - bw * 0.25f, py), Size(bw * 1.5f, cap), CornerRadius(cap / 2))
                }
            }
            5 -> { // LED: matriz de puntos encendidos
                val cols = bands
                val rows = max(6, (size.height / 7.dp.toPx()).toInt())
                val cw = size.width / cols
                val rh = size.height / rows
                val r = min(cw, rh) * 0.32f
                for (i in 0 until cols) {
                    val lit = (shown[i] * rows * 1.1f).toInt()
                    for (j in 0 until rows) {
                        val on = j < lit
                        val t = j.toFloat() / (rows - 1)
                        val col = if (on) lerpColor(c.primary, c.secondary, t) else c.ink.copy(alpha = 0.07f)
                        drawCircle(col, r, Offset(i * cw + cw / 2, size.height - (j * rh + rh / 2)))
                    }
                }
            }
            6 -> { // montañas: tres capas suaves con desfase
                for (layer in 2 downTo 0) {
                    val k = 0.55f + layer * 0.22f
                    val shifted = FloatArray(bands) { i -> shown[(i + layer * 5 + (data.time * (layer + 1)).toInt()) % bands] * (1f - layer * 0.18f) }
                    val col = lerpColor(c.primary, c.secondary, layer / 2f).copy(alpha = 0.28f + (2 - layer) * 0.22f)
                    val curve = smoothCurve(FloatArray(bands) { size.height - shifted[it] * size.height * k - 2f }, size.width)
                    drawMesh { fillBelow(curve, size.height, col, col) }
                }
            }
            7 -> { // línea: osciloscopio simétrico
                val mid = size.height / 2
                for (pass in 0..1) {
                    val ys = FloatArray(bands) { i ->
                        if (i == 0) return@FloatArray mid
                        val sign = if (i % 2 == 0) 1f else -1f
                        val amp = shown[i] * mid * 0.92f * (if (pass == 0) 1f else 0.55f)
                        mid + sign * amp * sin(data.time * 3f + i * 0.4f).let { 0.6f + 0.4f * it }
                    }
                    val alpha = if (pass == 0) 1f else 0.45f
                    drawMesh {
                        stroke(smoothCurve(ys, size.width), (if (pass == 0) 2.5f else 1.5f).dp.toPx()) { x ->
                            lerpColor(c.primary, c.secondary, 1f - abs(x / size.width * 2f - 1f)).let { it.copy(alpha = it.alpha * alpha) }
                        }
                    }
                }
            }
            else -> { // barras con reflejo
                val gap = size.width / bands
                val bw = gap * 0.66f
                val base = size.height * 0.78f
                for (i in 0 until bands) {
                    val bh = max(3f, shown[i] * base)
                    val x = i * gap + (gap - bw) / 2
                    drawRoundRect(brush, Offset(x, base - bh), Size(bw, bh), CornerRadius(bw / 2))
                    drawRoundRect(c.primary.copy(alpha = 0.16f), Offset(x, base + 3f), Size(bw, bh * 0.25f), CornerRadius(bw / 2))
                }
            }
        }
    }
}

// ── Curvas animadas como malla de triángulos ──
// Una curva nueva en cada cuadro no se puede dibujar con Path: Skia la rasteriza en la CPU y guarda cada
// versión como textura (cientos de MB en un minuto). Los triángulos van directos a la gráfica.

/** Curva suave que pasa por [ys] repartidos en [width]: x e y alternados. */
internal fun smoothCurve(ys: FloatArray, width: Float): FloatArray {
    val sub = 8
    val n = (ys.size - 1) * sub + 1
    val step = width / (ys.size - 1)
    val out = FloatArray(n * 2)
    for (k in 0 until n) {
        val i = min(k / sub, ys.size - 2)
        val t = (k - i * sub) / sub.toFloat()
        val s = 1f - t
        // Bézier con los dos controles a mitad de tramo: tangente horizontal en cada valor
        val b = 3f * s * t
        out[k * 2] = (i + b * 0.5f + t * t * t) * step
        out[k * 2 + 1] = ys[i] * (s * s * s + b * s) + ys[i + 1] * (b * t + t * t * t)
    }
    return out
}

internal class CurveMesh {
    val points = ArrayList<Offset>(2400)
    val colors = ArrayList<Color>(2400)
    val indices = ArrayList<Int>(12000)

    /** Une dos filas de [n] puntos con una banda de triángulos. */
    private fun band(a: Int, b: Int, n: Int) {
        for (k in 0 until n - 1) {
            indices += a + k; indices += b + k; indices += a + k + 1
            indices += a + k + 1; indices += b + k; indices += b + k + 1
        }
    }

    private inline fun row(n: Int, point: (Int) -> Offset, color: (Int) -> Color): Int {
        val first = points.size
        for (k in 0 until n) { points += point(k); colors += color(k) }
        return first
    }

    /** Relleno desde la curva hasta [bottom], con degradado vertical y el borde de arriba suavizado. */
    fun fillBelow(curve: FloatArray, bottom: Float, top: Color, end: Color) {
        val n = curve.size / 2
        val at = { k: Int -> lerpColor(top, end, (curve[k * 2 + 1] / bottom).coerceIn(0f, 1f)) }
        val fade = row(n, { Offset(curve[it * 2], curve[it * 2 + 1] - 0.7f) }, { at(it).copy(alpha = 0f) })
        val edge = row(n, { Offset(curve[it * 2], curve[it * 2 + 1] + 0.7f) }, { at(it) })
        val base = row(n, { Offset(curve[it * 2], bottom) }, { end })
        band(fade, edge, n)
        band(edge, base, n)
    }

    /** Trazo de [width] px con los dos bordes suavizados. */
    fun stroke(curve: FloatArray, width: Float, color: (x: Float) -> Color) {
        val n = curve.size / 2
        val nx = FloatArray(n)
        val ny = FloatArray(n)
        for (k in 0 until n) {
            val p = max(k - 1, 0) * 2
            val q = min(k + 1, n - 1) * 2
            val dx = curve[q] - curve[p]
            val dy = curve[q + 1] - curve[p + 1]
            val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1e-4f)
            nx[k] = -dy / len
            ny[k] = dx / len
        }
        val inner = (width / 2 - 0.5f).coerceAtLeast(0.1f)
        val outer = width / 2 + 0.7f
        var before = -1
        for (d in floatArrayOf(-outer, -inner, inner, outer)) {
            val now = row(n, { Offset(curve[it * 2] + nx[it] * d, curve[it * 2 + 1] + ny[it] * d) }) {
                val col = color(curve[it * 2])
                if (abs(d) == outer) col.copy(alpha = 0f) else col
            }
            if (before >= 0) band(before, now, n)
            before = now
        }
    }
}

private val meshPaint = Paint()

internal fun DrawScope.drawMesh(build: CurveMesh.() -> Unit) {
    val m = CurveMesh().apply(build)
    drawIntoCanvas { it.drawVertices(Vertices(VertexMode.Triangles, m.points, m.points, m.colors, m.indices), BlendMode.Dst, meshPaint) }
}

fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
    a.red + (b.red - a.red) * t,
    a.green + (b.green - a.green) * t,
    a.blue + (b.blue - a.blue) * t,
    a.alpha + (b.alpha - a.alpha) * t,
)

@Composable
fun MiniSpectrum(playing: Boolean, modifier: Modifier = Modifier) {
    SpectrumVisualizer(0, modifier.fillMaxWidth(), bands = 24, playing = playing, fps = 16)
}

// ───────────────────────── Acuarela realista ─────────────────────────

/** Estilos de las manchas del fondo. «Clásica» es la mancha original de la app. */
object WashStyles {
    const val CLASSIC = 0
    const val WATERCOLOR = 1
    const val SPLASH = 2
    const val INK = 3
    const val BLEED = 4
    val names = listOf("Clásica", "Acuarela", "Salpicadura", "Tinta sumi", "Degradado húmedo")
    val descriptions = listOf(
        "Las manchas suaves de siempre",
        "Capas de pigmento con borde seco y grano de papel",
        "Varias manchas de color con gotas y chorreones",
        "Tinta china con bordes de fibra, como el sumi-e",
        "Colores que se funden en mojado, sin salpicaduras",
    )
}

private const val WC_SIZE = 1152
/** Tamaño al que se guardan: son difusas y no se distinguen, con menos de la mitad de memoria. */
private const val WC_STORED = 768
private const val WC_R = 0.27f

private class WPoint(val x: Float, val y: Float, val v: Float)

private fun gauss(r: Random): Float {
    val u = r.nextFloat().coerceAtLeast(1e-6f)
    val v = r.nextFloat()
    return sqrt(-2f * ln(u)) * cos(2f * PI.toFloat() * v)
}

/** Deformación recursiva por puntos medios: cada tramo lleva su propia varianza, así salen lóbulos y entrantes. */
private fun deform(pts: List<WPoint>, depth: Int, r: Random, amount: Float = 1f): List<WPoint> {
    var cur = pts
    repeat(depth) {
        val out = ArrayList<WPoint>(cur.size * 2)
        for (i in cur.indices) {
            val a = cur[i]
            val b = cur[(i + 1) % cur.size]
            out += a
            val len = hypot(b.x - a.x, b.y - a.y)
            val sd = len * a.v * 0.42f * amount
            val nv = (a.v * (0.9f + gauss(r) * 0.12f)).coerceIn(0.05f, 1.3f)
            out += WPoint((a.x + b.x) / 2 + gauss(r).coerceIn(-2f, 2f) * sd, (a.y + b.y) / 2 + gauss(r).coerceIn(-2f, 2f) * sd, nv)
        }
        cur = out
    }
    return cur
}

private fun basePolygon(cx: Float, cy: Float, radius: Float, r: Random, wild: Float): List<WPoint> {
    val n = 12
    return List(n) { i ->
        val a = i / n.toFloat() * 2f * PI.toFloat() + gauss(r) * 0.08f
        val rad = radius * (1f + gauss(r) * 0.07f)
        WPoint(cx + cos(a) * rad, cy + sin(a) * rad, (0.25f + r.nextFloat() * 0.65f) * wild)
    }
}

private fun List<WPoint>.toPath() = Path().apply {
    forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
    close()
}

private fun Color.darker(f: Float) = Color(red * f, green * f, blue * f, alpha)

/** Una mancha dentro del lienzo: centro y radio en unidades del lienzo, dos colores que se funden. */
private class WBlob(val cx: Float, val cy: Float, val radius: Float, val a: Color, val b: Color)

/**
 * Pinta una mancha de acuarela en un mapa de bits (una sola vez; luego solo se mueve).
 * Técnica de capas: decenas de polígonos deformados casi transparentes que se acumulan, con el borde
 * más oscuro (el pigmento se seca en el borde), aclarados interiores, grano del papel y gotas.
 */
internal fun renderWatercolor(style: Int, palette: List<Color>, seed: Int): ImageBitmap {
    val s = WC_SIZE.toFloat()
    val bmp = ImageBitmap(WC_SIZE, WC_SIZE)
    val r = Random(seed * 7919 + style)
    val c0 = palette[0]
    val c1 = palette[1 % palette.size]
    val c2 = palette[2 % palette.size]
    val R = s * WC_R
    val mid = s / 2
    val blobs = when (style) {
        WashStyles.SPLASH -> listOf(
            WBlob(mid, mid, R * 0.92f, c0, c1),
            WBlob(mid + R * 0.55f, mid - R * 0.35f, R * 0.55f, c1, c2),
            WBlob(mid - R * 0.45f, mid + R * 0.45f, R * 0.5f, c2, c0),
        )
        WashStyles.INK -> listOf(WBlob(mid, mid, R, c0, c0), WBlob(mid + R * 0.25f, mid + R * 0.3f, R * 0.7f, c1, c1))
        WashStyles.BLEED -> listOf(WBlob(mid, mid, R * 1.08f, c0, c1))
        else -> listOf(WBlob(mid, mid, R, c0, c1), WBlob(mid + R * 0.35f, mid + R * 0.25f, R * 0.45f, c1, c1))
    }
    val layers = when (style) { WashStyles.INK -> 70; WashStyles.BLEED -> 72; WashStyles.SPLASH -> 46; else -> 60 }
    val layerAlpha = when (style) { WashStyles.INK -> 0.05f; WashStyles.BLEED -> 0.032f; WashStyles.SPLASH -> 0.045f; else -> 0.038f }
    val wild = when (style) { WashStyles.INK -> 1.05f; WashStyles.BLEED -> 0.7f; else -> 1f }

    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(bmp), Size(s, s)) {
        blobs.forEachIndexed { bi, blob ->
            val base = deform(basePolygon(blob.cx, blob.cy, blob.radius, r, wild), 3, r)
            val count = if (bi == 0) layers else (layers * 0.6f).toInt()
            val rims = ArrayList<Path>()
            // Halo húmedo: unas capas más grandes y muy tenues, el agua que se extendió más allá del pigmento
            if (style != WashStyles.INK) {
                val halo = deform(basePolygon(blob.cx, blob.cy, blob.radius * 1.1f, r, wild), 3, r)
                repeat(8) { drawPath(deform(halo, 4, r, 1.1f).toPath(), lerp(blob.a, blob.b, 0.5f), alpha = layerAlpha * 0.5f) }
            }
            // Tres familias de capas: cada una se corre un poco hacia su lado y lleva su propio tono,
            // así los dos colores se funden en mojado sin una línea de corte
            val diag = Offset(blob.radius * 0.16f, blob.radius * 0.12f)
            repeat(3) { fam ->
                val t = fam / 2f
                val shift = diag * (t - 0.5f) * 2f
                val famBase = deform(base.map { WPoint(it.x + shift.x, it.y + shift.y, it.v) }, 1, r, 0.6f)
                val famColor = lerp(blob.a, blob.b, t)
                repeat(count / 3) { k ->
                    val p = deform(famBase, 4, r, 1.0f).toPath()
                    drawPath(p, famColor, alpha = layerAlpha)
                    if (k % 4 == 0) rims += p
                }
                if (style == WashStyles.INK && fam == 0) {
                    // Núcleo más cargado de tinta
                    val core = deform(basePolygon(blob.cx, blob.cy, blob.radius * 0.55f, r, wild), 3, r)
                    repeat(18) { drawPath(deform(core, 3, r).toPath(), blob.a, alpha = 0.05f) }
                }
            }
            // Pigmento que se agrupa en motas: el moteado típico del papel mojado
            val clumps = when (style) { WashStyles.INK -> 6; WashStyles.BLEED -> 10; else -> 22 }
            repeat(clumps) {
                val ang = r.nextFloat() * 2f * PI.toFloat()
                val dist = blob.radius * 0.75f * sqrt(r.nextFloat())
                val cb = deform(basePolygon(blob.cx + cos(ang) * dist, blob.cy + sin(ang) * dist, blob.radius * (0.06f + r.nextFloat() * 0.14f), r, 1f), 2, r)
                val col = lerp(blob.a, blob.b, r.nextFloat()).darker(0.85f)
                repeat(6) { drawPath(deform(cb, 3, r).toPath(), col, alpha = 0.035f) }
            }
            // Borde seco: el pigmento se acumula en el contorno
            if (style != WashStyles.BLEED) {
                val rim = blob.a.darker(0.72f)
                rims.forEach { drawPath(it, rim, alpha = if (style == WashStyles.INK) 0.03f else 0.05f, style = Stroke(width = 2.2f)) }
            }
            // Aclarados («flores» de agua): zonas que pierden pigmento con borde algo más oscuro
            val blooms = when (style) { WashStyles.BLEED -> 4; WashStyles.INK -> 0; else -> 2 }
            repeat(blooms) {
                val ang = r.nextFloat() * 2f * PI.toFloat()
                val dist = blob.radius * (0.1f + r.nextFloat() * 0.5f)
                val bb = deform(basePolygon(blob.cx + cos(ang) * dist, blob.cy + sin(ang) * dist, blob.radius * (0.12f + r.nextFloat() * 0.2f), r, 1.1f), 3, r)
                repeat(8) { drawPath(deform(bb, 3, r, 1.2f).toPath(), Color.Black, alpha = 0.028f, blendMode = BlendMode.DstOut) }
                if (style != WashStyles.BLEED) drawPath(bb.toPath(), blob.a.darker(0.8f), alpha = 0.035f, style = Stroke(width = 1.4f))
            }
            // Grano del papel: puntitos de pigmento dentro de la mancha
            clipPath(base.toPath()) {
                val grain = if (style == WashStyles.BLEED) 2500 else 6000
                val dots = List(grain) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val d = blob.radius * 1.3f * sqrt(r.nextFloat())
                    Offset(blob.cx + cos(a) * d, blob.cy + sin(a) * d)
                }
                dots.chunked(grain / 3).forEachIndexed { i, chunk ->
                    drawPoints(chunk, PointMode.Points, blob.a.darker(0.55f), strokeWidth = 1.6f + i * 0.9f, cap = StrokeCap.Round, alpha = 0.16f - i * 0.04f)
                }
            }
            // Tinta: fibras del papel en el borde
            if (style == WashStyles.INK) {
                base.forEachIndexed { i, p ->
                    if (i % 2 != 0) return@forEachIndexed
                    val dx = p.x - blob.cx
                    val dy = p.y - blob.cy
                    val l = hypot(dx, dy).coerceAtLeast(1f)
                    val len = blob.radius * (0.03f + r.nextFloat() * 0.09f)
                    val jit = gauss(r) * 0.35f
                    val ex = p.x + (dx / l + jit * -dy / l) * len
                    val ey = p.y + (dy / l + jit * dx / l) * len
                    drawLine(blob.a, Offset(p.x, p.y), Offset(ex, ey), strokeWidth = 1f + r.nextFloat() * 1.5f, alpha = 0.12f + r.nextFloat() * 0.18f, cap = StrokeCap.Round)
                }
            }
        }
        // Salpicaduras: gotas de tamaño muy variable y algún chorreón
        val drops = when (style) { WashStyles.SPLASH -> 110; WashStyles.WATERCOLOR -> 18; WashStyles.INK -> 10; else -> 0 }
        repeat(drops) {
            val ang = r.nextFloat() * 2f * PI.toFloat()
            val dist = R * (0.95f + abs(gauss(r)) * 0.35f).coerceAtMost(1.75f)
            val rad = (s * 0.0018f * (1f + -ln(r.nextFloat().coerceAtLeast(1e-4f)) * 1.6f)).coerceAtMost(s * 0.016f)
            val col = if (r.nextBoolean()) c0 else c1
            val center = Offset(mid + cos(ang) * dist, mid + sin(ang) * dist)
            drawCircle(col, rad, center, alpha = 0.45f + r.nextFloat() * 0.4f)
            drawCircle(col.darker(0.7f), rad, center, alpha = 0.25f, style = Stroke(width = 1.2f))
        }
        val streaks = when (style) { WashStyles.SPLASH -> 6; WashStyles.WATERCOLOR -> 1; else -> 0 }
        repeat(streaks) {
            val ang = r.nextFloat() * 2f * PI.toFloat()
            val from = R * (0.75f + r.nextFloat() * 0.2f)
            val to = from + R * (0.15f + r.nextFloat() * 0.3f)
            val w0 = s * (0.0025f + r.nextFloat() * 0.0035f)
            val steps = 40
            val col = if (r.nextBoolean()) c0 else c1
            for (k in 0..steps) {
                val t = k / steps.toFloat()
                val d = from + (to - from) * t
                drawCircle(col, w0 * (1f - t * 0.6f), Offset(mid + cos(ang) * d, mid + sin(ang) * d), alpha = 0.35f)
            }
            drawCircle(col, w0 * 1.8f, Offset(mid + cos(ang) * (to + w0 * 3f), mid + sin(ang) * (to + w0 * 3f)), alpha = 0.6f)
        }
    }
    return bmp
}

/** Paleta de cada mancha según el estilo. */
internal fun washPalette(style: Int, i: Int, base: List<Color>, dark: Boolean): List<Color> = when (style) {
    WashStyles.INK -> {
        val ink = if (dark) Color(0xFFA9B3CC) else Color(0xFF231E2C)
        val soft = if (dark) Color(0xFF7D879E) else Color(0xFF5A5366)
        listOf(ink, soft, ink)
    }
    else -> listOf(base[i % base.size], base[(i + 1) % base.size], base[(i + 2) % base.size])
}
