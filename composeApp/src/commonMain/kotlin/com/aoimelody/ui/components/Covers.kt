package com.aoimelody.ui.components

import androidx.compose.runtime.remember
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.foundation.Canvas
import com.aoimelody.ui.theme.aoiShadow2
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Nightlife
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aoimelody.core.SmartList
import com.aoimelody.core.stableHue
import com.aoimelody.model.Playlist
import com.aoimelody.model.Track
import com.aoimelody.ui.theme.AoiLook
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiTheme
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.LocalAoiFonts
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape

/** Iconos disponibles para la portada de una playlist (clave guardada → icono). */
object PlaylistIcons {
    val all: List<Pair<String, ImageVector>> = listOf(
        "music" to Icons.Rounded.MusicNote,
        "headphones" to Icons.Rounded.Headphones,
        "heart" to Icons.Rounded.Favorite,
        "star" to Icons.Rounded.Star,
        "moon" to Icons.Rounded.Bedtime,
        "sun" to Icons.Rounded.WbSunny,
        "coffee" to Icons.Rounded.LocalCafe,
        "rain" to Icons.Rounded.Umbrella,
        "car" to Icons.Rounded.DirectionsCar,
        "flight" to Icons.Rounded.Flight,
        "gym" to Icons.Rounded.FitnessCenter,
        "party" to Icons.Rounded.Celebration,
        "night" to Icons.Rounded.Nightlife,
        "study" to Icons.Rounded.MenuBook,
        "work" to Icons.Rounded.Work,
        "game" to Icons.Rounded.SportsEsports,
        "mic" to Icons.Rounded.Mic,
        "piano" to Icons.Rounded.Piano,
        "nature" to Icons.Rounded.Park,
        "spark" to Icons.Rounded.AutoAwesome,
    )

    fun of(key: String): ImageVector? = all.firstOrNull { it.first == key }?.second
}

/** Degradado análogo de la marca, oscurecido hacia `night` para que el blanco siempre contraste. */
private fun coverBrush(c: AoiTheme, variant: Int): Brush {
    fun d(col: Color, k: Float) = lerp(col, c.night, k)
    val stops = when (((variant % 5) + 5) % 5) {
        0 -> listOf(d(c.aoiCyan, 0.15f), d(c.aoi, 0.35f), d(c.aoiAzure, 0.55f))
        1 -> listOf(d(c.aoi, 0.2f), d(c.aoiAzure, 0.5f))
        2 -> listOf(d(c.aoiAzure, 0.25f), d(c.aoiAzure, 0.7f))
        3 -> listOf(d(c.aoiCyan, 0.3f), d(c.aoiAzure, 0.45f))
        else -> listOf(d(c.aoi, 0.45f), d(c.aoiCyan, 0.2f))
    }
    return Brush.linearGradient(stops)
}

/** Motivo geométrico de fondo de cada portada. */
private enum class CoverPattern { Ripples, Bars, Stripes, Dots, Rays, Arcs }

private data class SmartStyle(val icon: ImageVector, val variant: Int, val pattern: CoverPattern)

private fun smartStyle(list: SmartList): SmartStyle = when (list) {
    SmartList.FAVORITES -> SmartStyle(Icons.Rounded.Favorite, 0, CoverPattern.Ripples)
    SmartList.MOST_PLAYED -> SmartStyle(Icons.Rounded.TrendingUp, 1, CoverPattern.Bars)
    SmartList.RECENT -> SmartStyle(Icons.Rounded.History, 3, CoverPattern.Arcs)
    SmartList.ADDED -> SmartStyle(Icons.Rounded.NewReleases, 2, CoverPattern.Stripes)
    SmartList.NEVER -> SmartStyle(Icons.Rounded.Explore, 3, CoverPattern.Dots)
    SmartList.TOP_RATED -> SmartStyle(Icons.Rounded.Star, 4, CoverPattern.Rays)
}

@Composable
private fun PatternLayer(pattern: CoverPattern) {
    val ink = Color.White.copy(alpha = 0.16f)
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val stroke = (w * 0.012f).coerceAtLeast(1.5f)
        when (pattern) {
            CoverPattern.Ripples -> for (i in 1..7) {
                drawCircle(ink, radius = w * 0.14f * i, center = Offset(w * 0.86f, h * 0.88f), style = Stroke(stroke))
            }
            CoverPattern.Bars -> {
                val heights = floatArrayOf(0.30f, 0.55f, 0.42f, 0.78f, 0.62f, 0.9f, 0.48f, 0.7f, 0.36f)
                val bw = w / (heights.size * 1.6f)
                heights.forEachIndexed { i, f ->
                    val bh = h * 0.55f * f
                    drawRoundRect(ink, Offset(bw * 0.3f + i * bw * 1.6f, h - bh), Size(bw, bh + bw), CornerRadius(bw / 2))
                }
            }
            CoverPattern.Stripes -> rotate(-30f) {
                var x = -w
                while (x < w * 2) {
                    drawRect(ink, Offset(x, -h), Size(w * 0.06f, h * 3))
                    x += w * 0.16f
                }
            }
            CoverPattern.Dots -> {
                val step = w / 9f
                for (iy in 0..9) for (ix in 0..9) {
                    val f = (ix + iy) / 18f
                    drawCircle(Color.White.copy(alpha = 0.05f + 0.2f * f), radius = step * 0.16f, center = Offset(ix * step + step / 2, iy * step + step / 2))
                }
            }
            CoverPattern.Rays -> {
                val center = Offset(w * 0.5f, h * 0.45f)
                for (i in 0 until 16) {
                    val a = (i / 16f) * 2 * PI.toFloat()
                    drawLine(ink, center, Offset(center.x + cos(a) * w, center.y + sin(a) * w), stroke * 1.4f)
                }
            }
            CoverPattern.Arcs -> for (i in 1..6) {
                drawArc(ink, -90f, 270f, false, Offset(-w * 0.12f * i, -w * 0.12f * i), Size(w * 0.24f * i, w * 0.24f * i), style = Stroke(stroke))
            }
        }
    }
}

/** Composición común: degradado análogo + motivo + icono + (opcional) texto japonés abajo a la izquierda. */
@Composable
private fun DesignedCover(icon: ImageVector, jp: String?, variant: Int, pattern: CoverPattern, modifier: Modifier, shape: Shape) {
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    BoxWithConstraints(modifier.clip(shape).background(coverBrush(c, variant)).border(1.dp, Color.White.copy(alpha = 0.14f), shape)) {
        val side = minOf(maxWidth, maxHeight)
        PatternLayer(pattern)
        Icon(icon, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(side * 0.34f))
        if (jp != null && side >= 96.dp) {
            val fs = with(LocalDensity.current) { (side * 0.09f).toSp() }
            Text(
                jp, color = Color.White.copy(alpha = 0.92f), fontFamily = fonts.jp, fontWeight = FontWeight.Bold, fontSize = fs,
                maxLines = 1, modifier = Modifier.align(Alignment.BottomStart).padding(side * 0.08f),
            )
        }
    }
}

/** Portada generada para una canción a partir de [seed], sin usar su carátula. */
@Composable
fun TrackCover(seed: String, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(AoiRadius.lg)) {
    val h = stableHue(seed)
    DesignedCover(Icons.Rounded.MusicNote, null, (h / 72f).toInt(), CoverPattern.entries[(h / 60f).toInt() % CoverPattern.entries.size], modifier, shape)
}

/** Portada diseñada de una lista inteligente. */
@Composable
fun SmartCover(list: SmartList, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(AoiRadius.lg)) {
    val st = smartStyle(list)
    DesignedCover(st.icon, list.jp, st.variant, st.pattern, modifier, shape)
}

/**
 * Portada de una playlist propia: imagen elegida, icono elegido o, si no hay ninguno,
 * mosaico de carátulas (o una nota musical si aún no tiene canciones con carátula).
 */
@Composable
fun PlaylistCover(
    p: Playlist,
    tracks: List<Track>,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(AoiRadius.lg),
    coverPath: String = p.coverPath,
    coverIcon: String = p.coverIcon,
    iconSize: Dp = 48.dp,
) {
    val icon = PlaylistIcons.of(coverIcon)
    when {
        coverPath.isNotBlank() -> Artwork(coverPath, p.id + coverPath, modifier, shape, sizePx = 512, iconSize = iconSize)
        icon != null -> {
            val h = stableHue(p.id)
            DesignedCover(icon, null, (h / 72f).toInt(), CoverPattern.entries[(h / 60f).toInt() % CoverPattern.entries.size], modifier, shape)
        }
        else -> {
            val arts = tracks.mapNotNull { it.artPath }.distinct().take(4)
            if (arts.size >= 4) {
                Column(modifier.clip(shape)) {
                    Row(Modifier.weight(1f)) {
                        Artwork(arts[0], arts[0], Modifier.weight(1f).fillMaxSize(), RoundedCornerShape(0.dp), sizePx = 200)
                        Artwork(arts[1], arts[1], Modifier.weight(1f).fillMaxSize(), RoundedCornerShape(0.dp), sizePx = 200)
                    }
                    Row(Modifier.weight(1f)) {
                        Artwork(arts[2], arts[2], Modifier.weight(1f).fillMaxSize(), RoundedCornerShape(0.dp), sizePx = 200)
                        Artwork(arts[3], arts[3], Modifier.weight(1f).fillMaxSize(), RoundedCornerShape(0.dp), sizePx = 200)
                    }
                }
            } else {
                Artwork(arts.firstOrNull(), p.id, modifier, shape, sizePx = 320, iconSize = iconSize)
            }
        }
    }
}


/**
 * Portada de álbum «apilada»: la carátula delante, un vinilo asomando por la derecha (con la
 * carátula como etiqueta) y dos fundas inclinadas detrás. Con `hovered` el vinilo sale un poco más.
 * Ocupa `width` de ancho y `width * 0.84` de alto.
 */
@Composable
fun AlbumStack(artPath: String?, seed: String, width: Dp, hovered: Boolean, modifier: Modifier = Modifier) {
    val c = LocalAoi.current
    val side = width * 0.78f
    val height = width * 0.84f
    val dur = com.aoimelody.ui.theme.AoiMotion.durationMs * 2
    val pull by androidx.compose.animation.core.animateFloatAsState(if (hovered) 1f else 0f, androidx.compose.animation.core.tween(dur), label = "vinyl")
    val spin by androidx.compose.animation.core.animateFloatAsState(if (hovered) 40f else 0f, androidx.compose.animation.core.tween(dur * 3), label = "spin")
    val shape = RoundedCornerShape(AoiRadius.md)
    val top = (height - side) / 2
    // Cinco recortes, un vinilo y una sombra por álbum: quieto, en modo fluido se copia ya dibujado
    val still = !hovered && pull == 0f && spin == 0f
    // Al retirar el ratón sigue dibujada en vivo hasta tener la imagen: vaciar el hueco parpadearía
    var touched by remember { mutableStateOf(false) }
    if (hovered) touched = true
    Frozen(AoiLook.economy && still, c, artPath, seed, width, AoiLook.shadow, AoiLook.cornerScale, AoiLook.cornerSmooth, modifier = modifier.size(width, height), bleed = 24.dp, shared = true, waitBlank = !touched) {
        // Fundas de detrás: la carátula atenuada y teñida, girada
        listOf(Triple(7f, 0.09f, -0.07f), Triple(3f, 0.045f, -0.035f)).forEach { (deg, dx, dy) ->
            androidx.compose.foundation.layout.Box(
                Modifier.offset(side * dx, top + side * dy).size(side)
                    .graphicsLayer { rotationZ = deg }
                    .clip(shape),
            ) {
                Artwork(artPath, seed, Modifier.fillMaxSize(), RoundedCornerShape(0.dp), sizePx = 200)
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(lerp(c.aoiAzure, c.night, 0.5f).copy(alpha = 0.62f)))
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().border(1.dp, Color.White.copy(alpha = 0.18f), shape))
            }
        }
        // Vinilo
        val disc = side * 0.94f
        androidx.compose.foundation.layout.Box(
            Modifier.offset(side * (0.30f + 0.10f * pull), top + (side - disc) / 2).size(disc).graphicsLayer { rotationZ = spin },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2
                val ctr = Offset(r, r)
                drawCircle(Brush.radialGradient(listOf(Color(0xFF26262C), Color(0xFF0B0B0F)), ctr, r), r, ctr)
                for (i in 0 until 9) drawCircle(Color.White.copy(alpha = 0.045f), r * (0.42f + i * 0.065f), ctr, style = Stroke(1f))
                // Reflejos en abanico
                drawArc(Color.White.copy(alpha = 0.10f), -60f, 28f, true, Offset.Zero, size)
                drawArc(Color.White.copy(alpha = 0.10f), 120f, 28f, true, Offset.Zero, size)
            }
            Artwork(artPath, seed, Modifier.align(Alignment.Center).size(disc * 0.36f), androidx.compose.foundation.shape.CircleShape, sizePx = 120)
            androidx.compose.foundation.layout.Box(Modifier.align(Alignment.Center).size(disc * 0.05f).clip(androidx.compose.foundation.shape.CircleShape).background(c.night))
        }
        // Carátula delante
        Artwork(
            artPath, seed,
            Modifier.offset(0.dp, top).size(side)
                .then(Modifier.aoiShadow2(shape, c.dark))
                .border(2.dp, Color.White.copy(alpha = 0.85f), shape),
            shape, sizePx = 360, iconSize = 42.dp,
        )
    }
}


/**
 * Portada de un género: mosaico con las carátulas de sus canciones; con una sola, esa; sin
 * ninguna, una portada diseñada con un icono afín al género (nunca un sello).
 */
@Composable
fun GenreCover(name: String, tracks: List<Track>, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(AoiRadius.lg)) {
    val arts = remember(tracks) { tracks.mapNotNull { it.artPath }.distinct().take(4) }
    when {
        arts.size >= 4 -> Column(modifier.clip(shape)) {
            Row(Modifier.weight(1f)) {
                Artwork(arts[0], arts[0], Modifier.weight(1f).fillMaxSize(), RoundedCornerShape(0.dp), sizePx = 200)
                Artwork(arts[1], arts[1], Modifier.weight(1f).fillMaxSize(), RoundedCornerShape(0.dp), sizePx = 200)
            }
            Row(Modifier.weight(1f)) {
                Artwork(arts[2], arts[2], Modifier.weight(1f).fillMaxSize(), RoundedCornerShape(0.dp), sizePx = 200)
                Artwork(arts[3], arts[3], Modifier.weight(1f).fillMaxSize(), RoundedCornerShape(0.dp), sizePx = 200)
            }
        }
        arts.isNotEmpty() -> Artwork(arts[0], name, modifier, shape, sizePx = 512, iconSize = 64.dp)
        else -> {
            val h = stableHue(name)
            DesignedCover(genreIcon(name), null, (h / 72f).toInt(), CoverPattern.entries[(h / 60f).toInt() % CoverPattern.entries.size], modifier, shape)
        }
    }
}

/** Icono aproximado según el nombre del género. */
fun genreIcon(name: String): ImageVector {
    val n = name.lowercase()
    return when {
        listOf("jazz", "blues", "soul", "piano", "classical", "clásic", "clasic").any { it in n } -> Icons.Rounded.Piano
        listOf("rock", "metal", "punk", "grunge").any { it in n } -> Icons.Rounded.Bolt
        listOf("pop", "idol", "k-pop", "j-pop", "kpop", "jpop").any { it in n } -> Icons.Rounded.Star
        listOf("electr", "edm", "house", "techno", "trance", "dance").any { it in n } -> Icons.Rounded.GraphicEq
        listOf("hip", "rap", "trap", "r&b", "rnb").any { it in n } -> Icons.Rounded.Mic
        listOf("anime", "game", "soundtrack", "ost", "vgm").any { it in n } -> Icons.Rounded.SportsEsports
        listOf("lofi", "lo-fi", "chill", "ambient", "city").any { it in n } -> Icons.Rounded.Bedtime
        listOf("folk", "acoustic", "acúst", "country").any { it in n } -> Icons.Rounded.Park
        else -> Icons.Rounded.Album
    }
}
