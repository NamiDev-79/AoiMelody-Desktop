package com.aoimelody.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.ShareLink
import com.aoimelody.model.TrackUser
import com.aoimelody.ui.components.Hsv
import com.aoimelody.ui.components.TrackCover
import com.aoimelody.ui.components.hasJapanese
import com.aoimelody.ui.theme.LocalAoiFonts
import com.aoimelody.ui.theme.ensureContrast

/** Plantillas de tarjeta musical. El tamaño es el de la red para la que están pensadas (a 3 px por dp). */
enum class ShareTemplate(val label: String, val use: String, val width: Dp, val height: Dp) {
    PORTADA("Portada", "Publicación", 360.dp, 450.dp),
    POSTER("Póster", "Publicación", 360.dp, 480.dp),
    VINILO("Vinilo", "Cuadrada", 360.dp, 360.dp),
    REPRODUCTOR("Reproductor", "Historia", 360.dp, 640.dp),
    BOLETO("Boleto", "Historia", 360.dp, 640.dp),
    PANORAMICA("Panorámica", "Chat y X", 480.dp, 270.dp);

    companion object {
        const val SCALE = 3f
        fun byName(n: String) = entries.firstOrNull { it.name == n } ?: PORTADA
    }
}

/** Colores sacados de la carátula para que la tarjeta combine con ella. */
class CoverColors(val vivid: Color, val swatches: List<Color>) {
    private val hsv = Hsv.of(vivid)
    val dark: Color = Color.hsv(hsv.h, (hsv.s * 0.75f).coerceAtMost(0.7f), 0.15f)
    val mid: Color = Color.hsv(hsv.h, (hsv.s * 0.8f).coerceAtMost(0.7f), 0.36f)
    val paper: Color = Color.hsv(hsv.h, (hsv.s * 0.09f).coerceAtMost(0.07f), 0.97f)
    val onDark: Color = vivid.ensureContrast(mid, 4.5f)
    val onPaper: Color = vivid.ensureContrast(paper, 4.5f)

    companion object {
        fun of(bmp: ImageBitmap?, fallback: Color): CoverColors {
            if (bmp == null) return CoverColors(fallback, listOf(1f, 0.8f, 0.6f, 0.4f, 0.2f).map { lerp(Color.Black, fallback, it) })
            val px = bmp.toPixelMap()
            val weight = FloatArray(24); val sum = Array(24) { FloatArray(3) }
            val count = HashMap<Int, Int>()
            val n = 48
            for (i in 0 until n) for (j in 0 until n) {
                val c = px[i * px.width / n, j * px.height / n]
                val h = Hsv.of(c)
                val b = (h.h / 15f).toInt().coerceIn(0, 23)
                val w = h.s * h.s * h.v
                weight[b] += w; sum[b][0] += c.red * w; sum[b][1] += c.green * w; sum[b][2] += c.blue * w
                val k = ((c.red * 7.99f).toInt() shl 6) or ((c.green * 7.99f).toInt() shl 3) or (c.blue * 7.99f).toInt()
                count[k] = (count[k] ?: 0) + 1
            }
            val best = weight.indices.maxBy { weight[it] }
            // Carátula casi sin color: se respeta y la tarjeta queda en grises
            val vivid = if (weight[best] < n * n * 0.004f) Color(0.62f, 0.64f, 0.68f)
            else Color(sum[best][0] / weight[best], sum[best][1] / weight[best], sum[best][2] / weight[best])
            val picked = ArrayList<Color>()
            for ((k, _) in count.entries.sortedByDescending { it.value }) {
                val c = Color(((k shr 6) + 0.5f) / 8f, (((k shr 3) and 7) + 0.5f) / 8f, ((k and 7) + 0.5f) / 8f)
                if (picked.all { distance(it, c) > 0.28f }) picked += c
                if (picked.size == 5) break
            }
            return CoverColors(vivid, picked)
        }

        private fun distance(a: Color, b: Color) = kotlin.math.sqrt((a.red - b.red).let { it * it } + (a.green - b.green).let { it * it } + (a.blue - b.blue).let { it * it })
    }
}

/** Todo lo que necesita una tarjeta, ya cargado: la imagen final se dibuja en un solo cuadro. */
class ShareCardData(
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val user: TrackUser?,
    val link: ShareLink,
    val qr: List<BooleanArray>?,
    val cover: ImageBitmap?,
    val blurred: ImageBitmap?,
    val colors: CoverColors,
) {
    val hasStats: Boolean get() = user != null && (user.favorite || user.rating > 0 || user.playCount > 0)
}

@Composable
fun ShareCard(template: ShareTemplate, d: ShareCardData) = Box(Modifier.size(template.width, template.height)) {
    when (template) {
        ShareTemplate.PORTADA -> PortadaCard(d)
        ShareTemplate.POSTER -> PosterCard(d)
        ShareTemplate.VINILO -> ViniloCard(d)
        ShareTemplate.REPRODUCTOR -> ReproductorCard(d)
        ShareTemplate.BOLETO -> BoletoCard(d)
        ShareTemplate.PANORAMICA -> PanoramicaCard(d)
    }
}

private val White = Color.White
private val Soft = Color.White.copy(alpha = 0.82f)

// ─────────── Plantillas ───────────

@Composable
private fun PortadaCard(d: ShareCardData) {
    Backdrop(d)
    Column(Modifier.fillMaxSize().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Cover(d, Modifier.shadow(18.dp, RoundedCornerShape(16.dp)).size(222.dp), RoundedCornerShape(16.dp))
        Spacer(Modifier.height(14.dp))
        Titles(d, White, Soft, 25, TextAlign.Center)
        Spacer(Modifier.weight(1f))
        Footer(d, White, Soft, d.colors.onDark)
    }
}

@Composable
private fun PosterCard(d: ShareCardData) {
    val ink = Color(0xFF17181C)
    val soft = Color(0xFF50525A)
    Column(Modifier.fillMaxSize().background(d.colors.paper).padding(20.dp)) {
        Cover(d, Modifier.size(320.dp), RectangleShape)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Titles(d, ink, soft, 23, titleLines = 1)
                Spacer(Modifier.weight(1f))
                if (d.hasStats) Stats(d, soft, d.colors.onPaper)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.End) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    d.colors.swatches.forEach { Box(Modifier.size(11.dp).background(it).border(0.5.dp, ink.copy(alpha = 0.15f))) }
                }
                Spacer(Modifier.weight(1f))
                QrCode(d)
                Text(d.link.label, style = style(soft, 8, d.link.label), maxLines = 1)
            }
        }
    }
}

@Composable
private fun ViniloCard(d: ShareCardData) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(d.colors.mid, d.colors.dark))))
    Column(Modifier.fillMaxSize().padding(22.dp)) {
        Box(Modifier.fillMaxWidth().height(190.dp)) {
            Box(Modifier.offset(x = 118.dp, y = 4.dp).size(182.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color(0xFF0C0C0E))
                    var r = size.minDimension / 2 * 0.95f
                    while (r > size.minDimension * 0.2f) { drawCircle(White.copy(alpha = 0.07f), r, style = Stroke(0.6.dp.toPx())); r -= 4.dp.toPx() }
                    // Reflejo del vinilo
                    drawCircle(Brush.sweepGradient(0f to White.copy(alpha = 0f), 0.08f to White.copy(alpha = 0.16f), 0.18f to White.copy(alpha = 0f), 0.5f to White.copy(alpha = 0f), 0.58f to White.copy(alpha = 0.16f), 0.68f to White.copy(alpha = 0f), 1f to White.copy(alpha = 0f)))
                }
                Cover(d, Modifier.size(66.dp), CircleShape)
                Box(Modifier.size(8.dp).background(Color(0xFF0C0C0E), CircleShape))
            }
            Cover(d, Modifier.shadow(14.dp, RoundedCornerShape(4.dp)).size(190.dp), RoundedCornerShape(4.dp))
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Titles(d, White, Soft, 22, titleLines = if (d.album.isBlank()) 2 else 1)
                Spacer(Modifier.weight(1f))
                if (d.hasStats) Stats(d, Soft, d.colors.onDark)
            }
            Spacer(Modifier.width(12.dp))
            LinkBlock(d, Soft)
        }
    }
}

@Composable
private fun ReproductorCard(d: ShareCardData) {
    Backdrop(d)
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 40.dp), verticalArrangement = Arrangement.Center) {
        Column(
            Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.34f), RoundedCornerShape(26.dp))
                .border(1.dp, White.copy(alpha = 0.18f), RoundedCornerShape(26.dp)).padding(20.dp),
        ) {
            Cover(d, Modifier.size(260.dp), RoundedCornerShape(14.dp))
            Spacer(Modifier.height(16.dp))
            Titles(d, White, Soft, 23)
            Spacer(Modifier.height(14.dp))
            Canvas(Modifier.fillMaxWidth().height(10.dp)) {
                val y = size.height / 2; val at = size.width * 0.38f; val w = 4.dp.toPx()
                drawLine(White.copy(alpha = 0.28f), Offset(w / 2, y), Offset(size.width - w / 2, y), w, StrokeCap.Round)
                drawLine(White, Offset(w / 2, y), Offset(at, y), w, StrokeCap.Round)
                drawCircle(White, 5.dp.toPx(), Offset(at, y))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(clock((d.durationMs * 0.38f).toLong()), style = style(Soft, 11, ""))
                Text(clock(d.durationMs), style = style(Soft, 11, ""))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SkipPrevious, null, tint = White, modifier = Modifier.size(34.dp))
                Box(Modifier.size(50.dp).background(White, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Pause, null, tint = d.colors.dark, modifier = Modifier.size(30.dp))
                }
                Icon(Icons.Rounded.SkipNext, null, tint = White, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(18.dp))
        Footer(d, White, Soft, d.colors.onDark)
    }
}

@Composable
private fun BoletoCard(d: ShareCardData) {
    val ink = Color(0xFF17181C)
    val soft = Color(0xFF50525A)
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(d.colors.mid, d.colors.dark))), contentAlignment = Alignment.Center) {
        val cut = 396.dp
        Column(
            Modifier.width(290.dp).height(510.dp).background(d.colors.paper, RoundedCornerShape(20.dp)).drawBehind {
                // Línea de corte con las muescas del color del fondo
                val y = cut.toPx(); val r = 11.dp.toPx()
                val bg = lerp(d.colors.mid, d.colors.dark, 0.72f)
                drawCircle(bg, r, Offset(0f, y)); drawCircle(bg, r, Offset(size.width, y))
                drawLine(ink.copy(alpha = 0.3f), Offset(r * 2, y), Offset(size.width - r * 2, y), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())))
            },
        ) {
            Column(Modifier.fillMaxWidth().height(cut).padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp)) {
                Cover(d, Modifier.size(254.dp), RoundedCornerShape(10.dp))
                Spacer(Modifier.height(12.dp))
                Titles(d, ink, soft, 22)
            }
            Row(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    if (d.hasStats) {
                        Stats(d, soft, d.colors.onPaper, stacked = true)
                        Spacer(Modifier.height(6.dp))
                    }
                    Text("AoiMelody", style = style(ink, 11, "", FontWeight.Bold))
                }
                LinkBlock(d, soft)
            }
        }
    }
}

@Composable
private fun PanoramicaCard(d: ShareCardData) {
    Backdrop(d)
    Row(Modifier.fillMaxSize()) {
        Cover(d, Modifier.size(270.dp), RectangleShape)
        Column(Modifier.weight(1f).fillMaxHeight().padding(18.dp)) {
            Titles(d, White, Soft, 22, titleLines = 3)
            Spacer(Modifier.weight(1f))
            if (d.hasStats) { Stats(d, Soft, d.colors.onDark, stacked = true); Spacer(Modifier.height(8.dp)) }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QrCode(d)
                Column {
                    Text("Escúchala", style = style(White, 12, "", FontWeight.Bold))
                    Text(d.link.label, style = style(Soft, 9, ""), maxLines = 1)
                    Text("AoiMelody", style = style(Soft, 9, ""))
                }
            }
        }
    }
}

// ─────────── Piezas ───────────

/** Carátula desenfocada con un velo del color de la canción, para que el texto blanco se lea siempre. */
@Composable
private fun Backdrop(d: ShareCardData) {
    Box(Modifier.fillMaxSize().background(d.colors.dark))
    d.blurred?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(d.colors.dark.copy(alpha = 0.60f), d.colors.dark.copy(alpha = 0.90f)))))
}

@Composable
private fun Cover(d: ShareCardData, modifier: Modifier, shape: Shape) {
    if (d.cover != null) Image(d.cover, null, modifier.clip(shape), contentScale = ContentScale.Crop)
    else TrackCover(d.title + d.artist, modifier, shape)
}

@Composable
private fun ColumnScope.Titles(d: ShareCardData, ink: Color, soft: Color, size: Int, align: TextAlign = TextAlign.Start, titleLines: Int = 2) {
    // Los títulos largos bajan un poco de cuerpo antes de cortarse
    val fs = if (d.title.length > 34) size - 5 else if (d.title.length > 20) size - 2 else size
    Text(d.title, style = style(ink, fs, d.title, FontWeight.Bold), textAlign = align, maxLines = titleLines, overflow = TextOverflow.Ellipsis)
    if (d.artist.isNotBlank()) Text(d.artist, style = style(soft, 14, d.artist), textAlign = align, maxLines = 1, overflow = TextOverflow.Ellipsis)
    if (d.album.isNotBlank()) Text(d.album, style = style(soft.copy(alpha = soft.alpha * 0.9f), 12, d.album), textAlign = align, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** Favorita, estrellas y escuchas: solo lo que el usuario tenga. */
@Composable
private fun Stats(d: ShareCardData, soft: Color, accent: Color, stacked: Boolean = false) {
    val u = d.user ?: return
    val marks: @Composable () -> Unit = {
        if (u.favorite) { Icon(Icons.Rounded.Favorite, null, tint = accent, modifier = Modifier.size(18.dp)); if (u.rating > 0) Spacer(Modifier.width(5.dp)) }
        if (u.rating > 0) repeat(5) { Icon(if (it < u.rating) Icons.Rounded.Star else Icons.Rounded.StarOutline, null, tint = accent, modifier = Modifier.size(18.dp)) }
    }
    val plays = if (u.playCount == 1) "1 escucha" else "${u.playCount} escuchas"
    if (stacked) {
        if (u.favorite || u.rating > 0) Row(verticalAlignment = Alignment.CenterVertically) { marks() }
        if (u.playCount > 0) Text(plays, style = style(soft, 14, ""))
    } else Row(verticalAlignment = Alignment.CenterVertically) {
        marks()
        if (u.playCount > 0) Text(plays, style = style(soft, 14, ""), maxLines = 1, modifier = Modifier.padding(start = if (u.favorite || u.rating > 0) 7.dp else 0.dp))
    }
}

@Composable
private fun Footer(d: ShareCardData, ink: Color, soft: Color, accent: Color) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
    Column(Modifier.weight(1f)) {
        if (d.hasStats) { Stats(d, soft, accent); Spacer(Modifier.height(6.dp)) }
        Text("Escúchala", style = style(ink, 12, "", FontWeight.Bold))
        Text(d.link.label, style = style(soft, 11, ""), maxLines = 1)
        Text("AoiMelody", style = style(soft, 11, ""))
    }
    QrCode(d)
}

@Composable
private fun LinkBlock(d: ShareCardData, soft: Color) = Column(horizontalAlignment = Alignment.End) {
    QrCode(d)
    Text(d.link.label, style = style(soft, 8, ""), maxLines = 1)
}

/** QR pequeño: módulos de 5 px con un enlace corto, de 3 px si el enlace es largo. */
@Composable
private fun QrCode(d: ShareCardData) {
    val qr = d.qr ?: return
    val n = qr.size + 6
    val module = if (qr.size <= 33) 5f else 3f
    Canvas(Modifier.size((n * module / ShareTemplate.SCALE).dp).clip(RoundedCornerShape(4.dp)).background(Color.White)) {
        val m = size.width / n
        qr.forEachIndexed { y, row -> row.forEachIndexed { x, on -> if (on) drawRect(Color.Black, Offset((x + 3) * m, (y + 3) * m), Size(m, m)) } }
    }
}

@Composable
private fun style(color: Color, size: Int, text: String, weight: FontWeight = FontWeight.Normal) = androidx.compose.ui.text.TextStyle(
    color = color, fontSize = size.sp, lineHeight = (size * 1.28f).sp, fontWeight = weight,
    fontFamily = if (text.hasJapanese()) LocalAoiFonts.current.jp else LocalAoiFonts.current.sans,
)

private fun clock(ms: Long): String = "${ms / 60000}:${(ms / 1000 % 60).toString().padStart(2, '0')}"
