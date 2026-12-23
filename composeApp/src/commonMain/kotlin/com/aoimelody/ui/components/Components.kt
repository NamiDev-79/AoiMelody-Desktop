package com.aoimelody.ui.components

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.State
import androidx.compose.foundation.Canvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.AppController
import com.aoimelody.core.LocalPlatform
import com.aoimelody.core.stableHue
import com.aoimelody.ui.theme.AoiMotion
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.AoiLook
import com.aoimelody.ui.theme.aoiShadow1
import com.aoimelody.ui.theme.LocalAoiFonts
import com.aoimelody.ui.theme.aoiShadow2

val LocalController = staticCompositionLocalOf<AppController> { error("Sin controlador") }

fun Modifier.handCursor() = pointerHoverIcon(PointerIcon.Hand)

/**
 * Capa de estado de lo pulsable: `state-hover` al pasar el ratón y `state-pressed` al pulsar,
 * con transición de 150 ms. Va después del fondo y antes del padding.
 */
fun Modifier.stateLayer(src: MutableInteractionSource, enabled: Boolean = true): Modifier = composed {
    val c = LocalAoi.current
    val hovered by src.collectIsHoveredAsState()
    val pressed by src.collectIsPressedAsState()
    val overlay by animateColorAsState(
        when {
            !enabled -> Color.Transparent
            pressed -> c.statePressed
            hovered -> c.stateHover
            else -> Color.Transparent
        },
        tween(AoiMotion.durationMs),
    )
    drawBehind { if (overlay.alpha > 0f) drawRect(overlay) }
}

/** Capa de estado solo de hover, para filas que usan `clickable` sin fuente de interacción propia. */
fun Modifier.stateLayer(): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    this.hoverable(src).stateLayer(src)
}

/**
 * Superficie de vidrio: relleno translúcido (78–80 %, o 90 % con imagen de fondo propia), reflejo superior
 * y canto iluminado. La opacidad mínima garantiza contraste del texto aunque cambie el fondo.
 * Sin bordes de tarjeta solo se conserva el de lo seleccionado.
 * `edge` permite un borde propio (p. ej. `line-strong` en lo pulsable o `aoi-ink` en lo seleccionado).
 */
fun Modifier.glassSurface(shape: Shape, fill: Color? = null, edge: Color? = null): Modifier = composed {
    val c = LocalAoi.current
    this.clip(shape)
        .background(fill ?: c.surfaceRaised)
        .then(if (AoiLook.sheen) Modifier.background(c.glassSheen) else Modifier)
        .then(
            when {
                edge != null && (AoiLook.borders || (edge != c.line && edge != c.lineStrong)) -> Modifier.border(1.dp, edge, shape)
                !AoiLook.borders -> Modifier
                AoiLook.edge -> Modifier.border(1.dp, c.glassEdge, shape)
                else -> Modifier.border(1.dp, c.line, shape)
            },
        )
}

/** Igual que [glassSurface] con un relleno en degradado (análogo) en lugar de color plano. */
fun Modifier.glassSurface(shape: Shape, fill: Brush): Modifier = composed {
    val c = LocalAoi.current
    this.clip(shape).background(fill)
        .then(if (AoiLook.sheen) Modifier.background(c.glassSheen) else Modifier)
        .then(if (!AoiLook.borders) Modifier else if (AoiLook.edge) Modifier.border(1.dp, c.glassEdge, shape) else Modifier.border(1.dp, c.line, shape))
}

/** Borde de una tarjeta que no usa [glassSurface]: desaparece con «Bordes de las tarjetas» desactivado. */
@Composable
fun Modifier.cardBorder(color: Color, shape: Shape): Modifier = if (AoiLook.borders) border(1.dp, color, shape) else this

/**
 * Tarjeta de vidrio con esquinas continuas. Con `floating = true` añade `shadow-2`.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    corner: Dp = AoiRadius.lg,
    strong: Boolean = false,
    padding: Dp = AoiSpace.s4,
    floating: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalAoi.current
    val shape = RoundedCornerShape(corner.coerceAtLeast(AoiRadius.lg))
    val glass = floating || strong
    Column(
        modifier
            .then(if (floating) Modifier.aoiShadow2(shape, c.dark) else Modifier.aoiShadow1(shape, c.dark))
            .glassSurface(shape, fill = if (glass) c.glassFill else c.surfaceRaised)
            .padding(padding),
        content = content,
    )
}

@Composable
fun rememberArtwork(path: String?, size: Int): ImageBitmap? {
    val platform = LocalPlatform.current
    val state = produceState(initialValue = path?.let { platform.cachedArtwork(it, size) }, path, size) {
        value = if (path == null) null else platform.loadArtwork(path, size)
    }
    FrozenDependency(state.value, loading = path != null && state.value == null)
    return state.value
}

fun seedBrush(seed: String, alt: Boolean = false): Brush {
    val h = stableHue(seed)
    val a = Color.hsv(h, 0.55f, if (alt) 0.55f else 0.85f)
    val b = Color.hsv((h + 48f) % 360f, 0.6f, if (alt) 0.35f else 0.6f)
    return Brush.linearGradient(listOf(a, b))
}

/**
 * Carátula. Sin imagen muestra una nota musical (o [placeholder]) sobre un velo de color
 * derivado de [seed], para que cada canción sin portada no se vea idéntica.
 */
@Composable
fun Artwork(
    path: String?,
    seed: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(AoiRadius.lg),
    sizePx: Int = 256,
    iconSize: Dp = 22.dp,
    placeholder: ImageVector = Icons.Rounded.MusicNote,
    /** Giro de la imagen dentro de [shape] (circular). Girar el recorte obligaría a rehacer su máscara en cada cuadro. */
    spin: State<Float>? = null,
) {
    val c = LocalAoi.current
    val bmp = rememberArtwork(path, sizePx)
    val turn = if (spin == null) Modifier else Modifier.graphicsLayer { rotationZ = spin.value }
    Box(
        modifier
            .clip(shape)
            .background(c.surfaceSunken)
            .border(1.dp, c.line, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(bmp, null, Modifier.fillMaxSize().then(turn), contentScale = ContentScale.Crop)
        } else {
            val h = stableHue(seed)
            Box(Modifier.fillMaxSize().then(turn).background(Brush.linearGradient(listOf(
                Color.hsv(h, 0.45f, 0.9f).copy(alpha = 0.22f), Color.hsv((h + 40f) % 360f, 0.5f, 0.7f).copy(alpha = 0.10f),
            ))))
            Icon(placeholder, null, tint = c.aoiInk.copy(alpha = 0.8f), modifier = Modifier.size(iconSize * 1.1f))
        }
    }
}

/** Botón de icono (40dp, `radius-sm`): `ink-muted` en reposo, `aoi-ink` activo. */
@Composable
fun IconBtn(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    active: Boolean = false,
    tint: Color? = null,
    enabled: Boolean = true,
    description: String? = null,
) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val fg by animateColorAsState(
        tint ?: when {
            !enabled -> c.inkMuted.copy(alpha = 0.4f)
            active -> c.aoiInk
            hovered -> c.ink
            else -> c.inkMuted
        },
        tween(AoiMotion.durationMs),
    )
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(AoiRadius.sm))
            .hoverable(src)
            .stateLayer(src, enabled)
            .clickable(enabled = enabled, interactionSource = src, indication = null, onClick = onClick)
            .then(if (enabled) Modifier.handCursor() else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = fg, modifier = Modifier.size(iconSize))
    }
}

/** Botón primario: relleno `aoi`, texto `on-aoi`, 40dp de alto (32 en pequeño), `radius-sm`. */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    small: Boolean = false,
) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(AoiRadius.sm)
    Row(
        modifier
            .height(if (small) 32.dp else 40.dp)
            .clip(shape)
            .background(c.aoi)
            .hoverable(src)
            .stateLayer(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .handCursor()
            .padding(horizontal = if (small) AoiSpace.s3 else AoiSpace.s4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(icon, null, tint = c.onAoi, modifier = Modifier.size(if (small) 16.dp else 20.dp))
        Text(text, style = AoiText.label.copy(color = c.onAoi, fontSize = if (small) 13.sp else 14.sp), maxLines = 1)
    }
}

/** Botón secundario: borde `line-strong`, texto `ink`. */
@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    small: Boolean = false,
    danger: Boolean = false,
) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(AoiRadius.sm)
    Row(
        modifier
            .height(if (small) 32.dp else 40.dp)
            .clip(shape)
            .border(1.dp, if (danger) c.ink else c.lineStrong, shape)
            .hoverable(src)
            .stateLayer(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .handCursor()
            .padding(horizontal = if (small) AoiSpace.s3 else AoiSpace.s4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(icon, null, tint = c.ink, modifier = Modifier.size(if (small) 16.dp else 20.dp))
        Text(text, style = AoiText.label.copy(fontSize = if (small) 13.sp else 14.sp), maxLines = 1)
    }
}

/** Chip de filtro: píldora de 32dp con borde `line-strong`; seleccionado en `aoi` con `on-aoi`. */
@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (selected) c.aoi else Color.Transparent, tween(AoiMotion.durationMs))
    Box(
        modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (selected) c.aoi else c.lineStrong, CircleShape)
            .hoverable(src)
            .stateLayer(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .handCursor()
            .padding(horizontal = AoiSpace.s3),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = AoiText.label.copy(color = if (selected) c.onAoi else c.ink), maxLines = 1)
    }
}

/**
 * Pestaña: etiqueta en `ink-muted`; la seleccionada en `aoi-ink` con filete superior de 2dp.
 * La subetiqueta japonesa acompaña en Kaisei Decol.
 */
@Composable
fun AoiTab(label: String, jp: String?, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val col by animateColorAsState(if (selected) c.aoiInk else c.inkMuted, tween(AoiMotion.durationMs))
    Row(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(AoiRadius.xs))
            .hoverable(src)
            .stateLayer(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .handCursor()
            .drawBehind { if (selected) drawRect(c.aoiInk, size = Size(size.width, 2.dp.toPx())) }
            .padding(horizontal = AoiSpace.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = AoiText.label.copy(color = col))
        if (jp != null && AoiLook.showJapanese) {
            Spacer(Modifier.width(AoiSpace.s2))
            Text(jp, style = AoiText.jaCaption.copy(color = col))
        }
    }
}

/**
 * Icono en una placa con velo del color del tema: sustituye a los antiguos sellos de kanji
 * en tarjetas de perfil, personalidad, vistas previas, etc.
 */
@Composable
fun IconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    size: Dp = 44.dp,
    shape: Shape = RoundedCornerShape(AoiRadius.sm),
) {
    val c = LocalAoi.current
    Box(
        modifier.size(size).clip(shape)
            .background(Brush.linearGradient(listOf(
                c.aoi.copy(alpha = if (active) 0.30f else 0.10f), c.aoiInk.copy(alpha = if (active) 0.14f else 0.05f),
            )))
            .border(1.dp, if (active) c.aoiInk.copy(alpha = 0.45f) else c.lineStrong, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (active) c.aoiInk else c.inkMuted, modifier = Modifier.size(size * 0.5f))
    }
}

/**
 * Pixel art a escala entera (cada píxel del dibujo ocupa los mismos píxeles de pantalla), centrado en su hueco.
 * [grow]: elige la escala entera más próxima aunque sobresalga un poco (accesorios puestos); si no, la mayor que cabe.
 */
@Composable
fun PixelImage(art: ImageBitmap, modifier: Modifier = Modifier, gray: Boolean = false, alpha: Float = 1f, grow: Boolean = false) {
    Canvas(modifier) {
        val fit = minOf(size.width, size.height) / maxOf(art.width, art.height)
        val whole = if (grow) fit.roundToInt() else (fit + 0.01f).toInt()
        val exact = whole >= 1 && (!grow || kotlin.math.abs(whole / fit - 1f) <= 0.2f)
        val k = if (exact) whole.toFloat() else fit
        val w = (art.width * k).roundToInt().coerceAtLeast(1)
        val h = (art.height * k).roundToInt().coerceAtLeast(1)
        drawImage(
            art, dstOffset = IntOffset(((size.width - w) / 2).roundToInt(), ((size.height - h) / 2).roundToInt()), dstSize = IntSize(w, h),
            alpha = alpha, filterQuality = if (exact) FilterQuality.None else FilterQuality.Medium,
            colorFilter = if (gray) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
        )
    }
}

/**
 * Insignia con arte pixel-art (logros, rangos). Si existe el PNG de [artKey] se dibuja sin
 * suavizar (como los sprites de las mascotas); si no, se usa [fallback] como icono. Sin conseguir: arte en gris y atenuado.
 */
@Composable
fun PixelArtBadge(
    artKey: String,
    fallback: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    accent: List<Color>? = null,
    shape: Shape = RoundedCornerShape(AoiRadius.sm),
) {
    val c = LocalAoi.current
    val platform = LocalPlatform.current
    val art = remember(artKey) { platform.pixelArt(artKey) }
    val tint = accent ?: listOf(c.aoi, c.aoiInk)
    Box(
        modifier.size(size).clip(shape)
            .background(
                if (active) Brush.linearGradient(tint.map { it.copy(alpha = 0.30f) })
                else SolidColor(c.surfaceSunken),
            )
            .border(1.5.dp, if (active) (accent?.last() ?: c.aoiInk) else c.lineStrong, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (art != null) {
            PixelImage(art, Modifier.fillMaxSize(), gray = !active, alpha = if (active) 1f else 0.5f)
        } else {
            Icon(fallback, null, tint = if (active) c.aoiInk else c.inkMuted, modifier = Modifier.size(size * 0.5f))
        }
    }
}

/** Título de sección (`title` 21) con subetiqueta japonesa en `ja-caption`. */
@Composable
fun SectionTitle(title: String, jp: String? = null, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
            Text(title, style = AoiText.title)
            if (jp != null && AoiLook.showJapanese) {
                Spacer(Modifier.width(AoiSpace.s2))
                Text(jp, style = AoiText.jaCaption, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
        trailing?.invoke()
    }
}

/** Cabecera de pantalla (`title-lg` 29) con subetiqueta japonesa y metadatos. */
@Composable
fun PageHeader(title: String, jp: String, subtitle: String? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(bottom = AoiSpace.s5), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(title, style = AoiText.titleLg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(AoiSpace.s3))
                if (AoiLook.showJapanese) Text(jp, style = AoiText.jaCaption.copy(fontSize = 13.sp), modifier = Modifier.padding(bottom = 6.dp))
            }
            if (subtitle != null) Text(subtitle, style = AoiText.meta.copy(fontFeatureSettings = "tnum"))
        }
        trailing?.invoke()
    }
}

@Composable
fun HeartButton(id: String, size: Dp = 32.dp) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val fav = ctl.isFavorite(id)
    IconBtn(
        if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
        onClick = { ctl.toggleFavorite(id) },
        size = size, iconSize = size * 0.55f,
        tint = if (fav) c.aoiInk else null,
        description = if (fav) "Quitar de favoritas" else "Añadir a favoritas",
    )
}

@Composable
fun Stars(rating: Int, onRate: (Int) -> Unit, size: Dp = 16.dp) {
    val c = LocalAoi.current
    Row {
        for (i in 1..5) {
            Icon(
                if (i <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Valorar con $i",
                tint = if (i <= rating) c.aoiInk else c.inkMuted,
                modifier = Modifier.size(size).clickable { onRate(i) }.handCursor(),
            )
        }
    }
}

/** Barra de progreso fina (4 a 8dp) en `aoi-ink` plano sobre `surface-sunken`. */
@Composable
fun ProgressLine(progress: Float, modifier: Modifier = Modifier, height: Dp = 6.dp, @Suppress("UNUSED_PARAMETER") brush: Brush? = null) {
    val c = LocalAoi.current
    val anim by animateFloatAsState(progress.coerceIn(0f, 1f), tween(300))
    Box(
        modifier.height(height.coerceIn(4.dp, 8.dp)).clip(CircleShape).background(c.surfaceSunken)
            .drawBehind {
                if (anim > 0f) drawRoundRect(c.aoiInk, size = Size(size.width * anim, size.height), cornerRadius = CornerRadius(size.height / 2))
            },
    )
}

/** Estado vacío honesto: icono, título y una frase que dice qué hacer. */
@Composable
fun EmptyState(
    @Suppress("UNUSED_PARAMETER") emoji: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    action: @Composable (() -> Unit)? = null,
) {
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    Column(modifier.fillMaxWidth().padding(AoiSpace.s6), horizontalAlignment = Alignment.CenterHorizontally) {
        if (icon != null) {
            Icon(icon, null, tint = c.inkMuted, modifier = Modifier.size(40.dp))
        } else {
            IconTile(Icons.Rounded.LibraryMusic, size = 72.dp, shape = CircleShape)
        }
        Spacer(Modifier.height(AoiSpace.s3))
        Text(title, style = AoiText.heading, textAlign = TextAlign.Center)
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(AoiSpace.s1))
            Text(subtitle, style = AoiText.meta, textAlign = TextAlign.Center)
        }
        if (action != null) { Spacer(Modifier.height(AoiSpace.s4)); action() }
    }
}

/** Barras de sonido animadas (marca) que indican la pista en reproducción. */
@Composable
fun PlayingBars(playing: Boolean, modifier: Modifier = Modifier, color: Color? = null) {
    val c = LocalAoi.current
    val col = color ?: c.aoiInk
    val clock = rememberLoopMillis(playing, 16)
    Box(modifier.size(16.dp).drawBehind {
        val ms = clock.longValue
        val hs = if (playing) listOf(0.2f + 0.8f * pingPong(ms, 420), 1f - 0.7f * pingPong(ms, 530), 0.4f + 0.5f * pingPong(ms, 370)) else listOf(0.3f, 0.5f, 0.35f)
        val w = size.width / 5
        hs.forEachIndexed { i, h ->
            val bh = size.height * h
            drawRoundRect(col, Offset(i * w * 2f, size.height - bh), Size(w, bh), CornerRadius(w / 2))
        }
    })
}

@Composable
fun AoiSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalAoi.current
    Switch(
        checked, onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = c.onAoi,
            checkedTrackColor = c.aoi,
            checkedBorderColor = c.aoi,
            uncheckedThumbColor = c.inkMuted,
            uncheckedTrackColor = c.surfaceSunken,
            uncheckedBorderColor = c.lineStrong,
        ),
        modifier = Modifier.handCursor(),
    )
}

/** Campo de texto: 40dp, `surface-sunken`, borde `line-strong`; foco con anillo de 2dp `focus`. */
@Composable
fun AoiTextField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leading: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
) {
    val c = LocalAoi.current
    val ctl = LocalController.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(AoiRadius.sm)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = singleLine,
        textStyle = AoiText.body,
        cursorBrush = SolidColor(c.aoiInk),
        modifier = modifier.onFocusChanged {
            focused = it.isFocused
            ctl.ui.textFocused = it.isFocused
        },
        decorationBox = { inner ->
            Row(
                Modifier
                    .height(40.dp)
                    .clip(shape)
                    .background(c.surfaceSunken)
                    .border(if (focused) 2.dp else 1.dp, if (focused) c.focus else c.lineStrong, shape)
                    .padding(horizontal = AoiSpace.s3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) { leading(); Spacer(Modifier.width(AoiSpace.s2)) }
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, style = AoiText.body.copy(color = c.inkMuted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
            }
        },
    )
}

/** Tarjeta de estadística: etiqueta, cifra grande con números tabulares. Plana, sin hover. */
@Composable
fun StatTile(
    @Suppress("UNUSED_PARAMETER") emoji: String,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") accent: Color? = null,
    @Suppress("UNUSED_PARAMETER") icon: ImageVector? = null,
    jp: String? = null,
) {
    GlassCard(modifier, corner = AoiRadius.md, padding = AoiSpace.s4) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(label, style = AoiText.label.copy(color = LocalAoi.current.inkMuted), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (jp != null && AoiLook.showJapanese) {
                Spacer(Modifier.width(AoiSpace.s2))
                Text(jp, style = AoiText.jaCaption, maxLines = 1)
            }
        }
        Spacer(Modifier.height(AoiSpace.s1))
        Text(value, style = AoiText.stat.copy(fontSize = 29.sp, lineHeight = 34.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun VDivider(modifier: Modifier = Modifier) {
    val c = LocalAoi.current
    Box(modifier.width(1.dp).fillMaxHeight().background(c.line))
}

/** Contenedor pulsable genérico con estado de hover (y capa de estado si es pulsable). */
@Composable
fun HoverBox(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable BoxScope.(hovered: Boolean) -> Unit) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    Box(
        modifier.hoverable(src).then(
            if (onClick != null) Modifier.clickable(interactionSource = src, indication = null, onClick = onClick).handCursor() else Modifier,
        ),
    ) { content(hovered) }
}

/** ¿Contiene kana o kanji? El texto japonés va en Kaisei Decol; nunca se traduce. */
fun String.hasJapanese(): Boolean = any {
    it in '぀'..'ヿ' || it in '一'..'鿿' || it in 'ｦ'..'ﾟ' || it in '㐀'..'䶿'
}

/** Estilo para un título de pista: `body-strong` en Oxygen o `ja-body` en Kaisei Decol si es japonés. */
@Composable
fun trackTitleStyle(title: String): TextStyle =
    if (title.hasJapanese()) AoiText.jaBody.copy(fontWeight = FontWeight.Bold) else AoiText.bodyStrong

private val emojiRegex = Regex("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{2B00}-\\x{2BFF}\\x{FE0F}\\x{200D}\\x{20E3}]")

/** Limpia textos según el tono del sistema: sin emojis, sin «¡!» ni «~». */
fun String.cleanCopy(): String =
    replace(emojiRegex, "").replace("¡", "").replace("!", "").replace("~", "").replace(Regex("\\s{2,}"), " ").trim()
