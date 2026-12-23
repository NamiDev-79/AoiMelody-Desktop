package com.aoimelody.ui.screens

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import com.aoimelody.core.StatsSummary
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.HoverBox
import kotlinx.datetime.LocalDate
import com.aoimelody.ui.theme.AoiLook
import com.aoimelody.core.MONTHS_SHORT
import com.aoimelody.core.DAYPARTS
import com.aoimelody.core.delta
import com.aoimelody.core.Recaps
import com.aoimelody.core.Insight
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.ui.graphics.vector.ImageVector
import com.aoimelody.ui.components.IconTile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.Ranked
import com.aoimelody.core.Screen
import com.aoimelody.core.StatsEngine
import com.aoimelody.core.WEEKDAYS_SHORT
import com.aoimelody.core.formatCount
import com.aoimelody.core.formatListen
import com.aoimelody.core.formatPercent
import com.aoimelody.ui.components.Artwork
import com.aoimelody.ui.components.Chip
import com.aoimelody.ui.components.EmptyState
import com.aoimelody.ui.components.GlassCard
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.ProgressLine
import com.aoimelody.ui.components.SectionTitle
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.components.cleanCopy
import com.aoimelody.ui.components.trackTitleStyle
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.rounded.CalendarMonth
import com.aoimelody.ui.theme.LocalAoi

/**
 * Lo primero es lo que apetece mirar (tu música, con carátulas) y se explica solo. Las cifras sueltas y las gráficas de
 * detalle siguen estando, detrás de «Ver todos los datos».
 */
@Composable
fun StatsScreen() {
    val ctl = LocalController.current
    var period by remember { mutableStateOf(1) } // 0 = 7 días, 1 = 30 días, 2 = 12 meses, 3 = siempre
    var details by remember { mutableStateOf(false) }
    val days = when (period) { 0 -> 7; 1 -> 30; 2 -> 365; else -> null }
    val s = remember(ctl.events, period) { StatsEngine.compute(ctl.events, days) }
    val prev = remember(ctl.events, period) { if (days == null) null else StatsEngine.previous(ctl.events, s) }
    // Las cifras y gráficas «crecen» al entrar y al cambiar de periodo.
    val grow = remember { Animatable(0f) }
    LaunchedEffect(period) { grow.snapTo(0f); grow.animateTo(1f, tween(if (AoiLook.reduceMotion || AoiLook.economy) 0 else 700, easing = FastOutSlowInEasing)) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(32.dp), verticalArrangement = Arrangement.spacedBy(38.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Estadísticas", "統計", Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("7 días", "30 días", "12 meses", "Siempre").forEachIndexed { i, l -> Chip(l, period == i, { period = i }) }
                }
            }
        }
        if (s.plays == 0 && s.totalMs == 0L) {
            item { EmptyState("", "Aún no hay datos en este periodo", "Pon algo de música y vuelve") }
            item { RecapShortcuts() }
            return@LazyColumn
        }
        item { TimeHero(s, prev) { grow.value } }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s6), verticalAlignment = Alignment.Bottom) {
                Podium(s.topTracks.take(3), Modifier.weight(1.15f))
                ArtistBubbles(s.topArtists.take(4), Modifier.weight(1f)) { grow.value }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s6), verticalAlignment = Alignment.CenterVertically) {
                ListeningClock(s, Modifier.weight(1.15f)) { grow.value }
                Curiosities(s, prev, Modifier.weight(1f))
            }
        }
        item { RecapShortcuts() }
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                GhostButton(
                    if (details) "Ocultar los datos" else "Ver todos los datos", { details = !details },
                    icon = if (details) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                )
            }
        }
        if (details) statsDetails(s)
    }
}

/** El tiempo de música en grande y su ritmo en barras. La comparación solo sale si es buena noticia. */
@Composable
private fun TimeHero(s: StatsSummary, prev: StatsSummary?, grow: () -> Float) {
    val c = LocalAoi.current
    Row(verticalAlignment = Alignment.Bottom) {
        Column(Modifier.width(300.dp)) {
            Text(formatListen((s.totalMs * grow()).toLong()), style = AoiText.stat.copy(fontSize = 50.sp, lineHeight = 56.sp), maxLines = 1)
            Text("de música", style = AoiText.body.copy(color = c.inkMuted))
            Spacer(Modifier.height(AoiSpace.s3))
            Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s4)) {
                val up = prev?.let { delta(s.totalMs, it.totalMs) }?.let { (it * 100).toInt() } ?: 0
                if (up in 1..999) Highlight(Icons.Rounded.TrendingUp, "+$up%")
                if (s.currentStreak >= 2) Highlight(Icons.Rounded.LocalFireDepartment, "${s.currentStreak} días seguidos")
            }
        }
        Spacer(Modifier.width(AoiSpace.s5))
        RhythmBars(s.daily, Modifier.weight(1f), grow)
    }
}

@Composable
private fun Highlight(icon: ImageVector, text: String) {
    val c = LocalAoi.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = c.aoiInk, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = AoiText.label.copy(color = c.aoiInk), maxLines = 1)
    }
}

/** Agrupa los días para que siempre haya pocas barras: por día, por mes o por año. */
internal fun rhythm(daily: List<Pair<LocalDate, Long>>): List<Pair<String, Long>> {
    if (daily.size <= 31) return daily.map { (d, v) -> "${d.dayOfMonth} ${MONTHS_SHORT[d.monthNumber - 1].lowercase()}" to v }
    val months = daily.groupBy { it.first.year to it.first.monthNumber }
    if (months.size <= 24) return months.map { (k, l) -> "${MONTHS_SHORT[k.second - 1]} ${k.first}" to l.sumOf { it.second } }
    return daily.groupBy { it.first.year }.map { (y, l) -> "$y" to l.sumOf { it.second } }
}

/** Barras sin ejes ni rejilla: la mejor va resaltada y con su etiqueta; al pasar el ratón, la que señales. */
@Composable
private fun RhythmBars(daily: List<Pair<LocalDate, Long>>, modifier: Modifier, grow: () -> Float) {
    val c = LocalAoi.current
    val bars = remember(daily) { rhythm(daily) }
    val max = bars.maxOf { it.second }.coerceAtLeast(1L)
    val best = bars.indices.maxBy { bars[it].second }
    var hover by remember(bars) { mutableStateOf<Int?>(null) }
    val shown = hover ?: best
    Column(modifier) {
        val (label, ms) = bars[shown]
        Text(
            "$label · ${if (ms > 0) formatListen(ms) else "sin música"}", style = AoiText.label.copy(color = c.aoiInk), maxLines = 1,
            modifier = Modifier.align(BiasAlignment.Horizontal(((shown + 0.5f) / bars.size * 2 - 1).coerceIn(-1f, 1f))),
        )
        Spacer(Modifier.height(6.dp))
        Canvas(
            Modifier.fillMaxWidth().height(120.dp).pointerInput(bars) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent()
                        val x = e.changes.firstOrNull()?.position?.x
                        hover = if (e.type == PointerEventType.Exit || x == null) null else (x * bars.size / size.width).toInt().coerceIn(0, bars.lastIndex)
                    }
                }
            },
        ) {
            val slot = size.width / bars.size
            val bw = (slot * 0.62f).coerceAtMost(34.dp.toPx())
            val stub = 4.dp.toPx()
            bars.forEachIndexed { i, (_, v) ->
                val h = (v.toFloat() / max * size.height * grow()).coerceAtLeast(stub)
                val color = if (i == shown) c.aoiInk else if (v == 0L) c.ink.copy(alpha = 0.10f) else c.aoi.copy(alpha = 0.45f)
                drawRoundRect(color, Offset(i * slot + (slot - bw) / 2, size.height - h), Size(bw, h), CornerRadius(minOf(bw / 2, 6.dp.toPx())))
            }
        }
    }
}

/** Las tres canciones más escuchadas en un podio de carátulas. */
@Composable
private fun Podium(top: List<Ranked>, modifier: Modifier) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    BoxWithConstraints(modifier) {
        val big = ((maxWidth - 32.dp) / 2.5f).coerceAtMost(200.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
            listOf(1, 0, 2).filter { it < top.size }.forEach { i ->
                val r = top[i]
                val side = if (i == 0) big else big * 0.75f
                val t = r.trackId?.let { ctl.trackById[it] }
                HoverBox(Modifier.width(side), onClick = { t?.let { ctl.playTrack(it.id, top.mapNotNull { x -> x.trackId }) } }) { hovered ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(contentAlignment = Alignment.BottomCenter) {
                            Artwork(t?.artPath, t?.albumKey ?: r.key, Modifier.padding(bottom = 16.dp).size(side), RoundedCornerShape(AoiRadius.lg), sizePx = 360, iconSize = 36.dp)
                            Box(
                                Modifier.size(34.dp).clip(CircleShape).background(if (i == 0 || hovered) c.aoi else c.surfaceRaised).border(2.dp, c.surfaceBase, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (hovered) Icon(Icons.Rounded.PlayArrow, "Reproducir", tint = c.onAoi, modifier = Modifier.size(20.dp))
                                else Text("${i + 1}", style = AoiText.bodyStrong.copy(color = if (i == 0) c.onAoi else c.ink))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(r.key, style = trackTitleStyle(r.key), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${r.plays} ${if (r.plays == 1) "vez" else "veces"}", style = AoiText.meta, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Los artistas en burbujas: cuanto más los escuchas, más grandes. */
@Composable
private fun ArtistBubbles(top: List<Ranked>, modifier: Modifier, grow: () -> Float) {
    val ctl = LocalController.current
    val tracks = ctl.visibleTracks
    val covers = remember(top, tracks) { top.map { r -> tracks.firstOrNull { it.artistName == r.key && it.artPath != null } ?: tracks.firstOrNull { r.key in it.artistName } } }
    val max = top.firstOrNull()?.ms?.coerceAtLeast(1L) ?: 1L
    BoxWithConstraints(modifier) {
        // El área, y no el diámetro, es proporcional al tiempo; con un mínimo para que se reconozcan
        val sizes = top.map { kotlin.math.sqrt(it.ms.toFloat() / max).coerceAtLeast(0.5f) }
        val gap = 14.dp
        val unit = ((maxWidth - gap * (top.size - 1).coerceAtLeast(0)) / sizes.sum().coerceAtLeast(1f)).coerceAtMost(150.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.Bottom) {
            top.forEachIndexed { i, r ->
                val side = unit * sizes[i]
                HoverBox(Modifier.width(side), onClick = { ctl.ui.go(Screen.ArtistDetail(r.key)) }) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Artwork(
                            covers[i]?.artPath, covers[i]?.albumKey ?: r.key,
                            Modifier.size(side).graphicsLayer { val k = 0.6f + 0.4f * grow(); scaleX = k; scaleY = k }, CircleShape, sizePx = 240, iconSize = 28.dp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            r.key, style = trackTitleStyle(r.key).copy(fontSize = 13.sp, lineHeight = 17.sp), textAlign = TextAlign.Center,
                            minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** Un reloj de 24 horas: cada raya es una hora, más larga cuanta más música. En el centro, tu momento del día. */
@Composable
private fun ListeningClock(s: StatsSummary, modifier: Modifier, grow: () -> Float) {
    val c = LocalAoi.current
    val (kind, text) = StatsEngine.personality(s)
    val max = (s.byHour.maxOrNull() ?: 0L).coerceAtLeast(1L)
    var hover by remember(s) { mutableStateOf<Int?>(null) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) {
            Canvas(
                Modifier.fillMaxSize().pointerInput(s) {
                    awaitPointerEventScope {
                        while (true) {
                            val e = awaitPointerEvent()
                            val p = e.changes.firstOrNull()?.position
                            hover = if (e.type == PointerEventType.Exit || p == null) null else hourAt(p.x - size.width / 2f, p.y - size.height / 2f)
                        }
                    }
                },
            ) {
                val inner = size.minDimension * 0.24f
                val outer = size.minDimension * 0.5f - 4.dp.toPx()
                for (h in 0 until 24) {
                    val a = (h + 0.5f) / 24f * 2 * kotlin.math.PI - kotlin.math.PI / 2
                    val dir = Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat())
                    val v = s.byHour[h].toFloat() / max
                    val color = if (h == (hover ?: s.peakHour)) c.aoiInk else if (v == 0f) c.ink.copy(alpha = 0.14f) else c.aoi.copy(alpha = 0.55f)
                    drawLine(color, center + dir * inner, center + dir * (inner + (outer - inner) * (v * grow()).coerceAtLeast(0.03f)), 8.dp.toPx(), StrokeCap.Round)
                }
            }
            val h = hover
            if (h == null) Icon(personalityIcon(kind), null, tint = c.aoiInk, modifier = Modifier.size(40.dp))
            else Text("$h h", style = AoiText.heading.copy(color = c.aoiInk))
        }
        Spacer(Modifier.width(AoiSpace.s4))
        Column(Modifier.weight(1f)) {
            Text(text.cleanCopy().substringBefore(":"), style = AoiText.titleLg)
            Text(hover?.let { formatListen(s.byHour[it]) } ?: "Sobre todo a las ${s.peakHour}:00", style = AoiText.body.copy(color = c.inkMuted))
        }
    }
}

/** Hora (0 a 23) hacia la que apunta un punto del reloj, con las 0 h arriba. */
internal fun hourAt(dx: Float, dy: Float): Int {
    val turn = kotlin.math.atan2(dy, dx) / (2 * kotlin.math.PI) + 0.25
    return ((turn - kotlin.math.floor(turn)) * 24).toInt().coerceIn(0, 23)
}

private fun question(i: Insight): String = when (i.icon) {
    "movie" -> "¿Cuántas películas caben en tu música?"
    "time" -> "¿Y si sonara todo seguido?"
    "artist" -> "¿Quién acapara tus oídos?"
    "discover" -> "¿Exploras o repites?"
    "session" -> "¿Cuánto aguantas sin parar?"
    "skip" -> "¿Llegas al final de las canciones?"
    "daypart" -> "¿Cuándo suenas más?"
    else -> "¿Escuchas más que antes?"
}

/** Los datos curiosos, de uno en uno: primero la pregunta y, al tocarla, la respuesta. */
@Composable
private fun Curiosities(s: StatsSummary, prev: StatsSummary?, modifier: Modifier) {
    val c = LocalAoi.current
    // «Escuchas menos» no aporta nada: no se cuenta
    val list = remember(s, prev) { StatsEngine.insights(s, prev).filter { it.icon != "down" } }
    if (list.isEmpty()) { Spacer(modifier); return }
    var step by remember(s) { mutableStateOf(0) } // par = pregunta, impar = respuesta
    val fact = list[step / 2 % list.size]
    val open = step % 2 == 1
    val shape = RoundedCornerShape(AoiRadius.lg)
    val src = remember { MutableInteractionSource() }
    Column(
        modifier.height(210.dp).clip(shape)
            .background(Brush.linearGradient(listOf(c.aoi.copy(alpha = if (open) 0.55f else 0.28f), c.secondary.copy(alpha = if (open) 0.35f else 0.16f))))
            .hoverable(src).stateLayer(src).clickable(interactionSource = src, indication = null) { step++ }.handCursor().padding(AoiSpace.s5),
    ) {
        Icon(insightIcon(fact.icon), null, tint = c.aoiInk, modifier = Modifier.size(28.dp))
        Spacer(Modifier.weight(1f))
        Text(if (open) fact.title else question(fact), style = AoiText.title.copy(fontSize = 23.sp, lineHeight = 29.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (open) "Otra" else "Descúbrelo", style = AoiText.label, modifier = Modifier.weight(1f))
            list.indices.forEach { i ->
                Box(Modifier.padding(start = 5.dp).size(6.dp).clip(CircleShape).background(if (i == step / 2 % list.size) c.aoiInk else c.ink.copy(alpha = 0.22f)))
            }
        }
    }
}

/** Todo lo demás, para quien quiera mirarlo con calma. */
private fun LazyListScope.statsDetails(s: StatsSummary) {
    item {
        val facts = listOf(
            formatCount(s.plays.toLong()) to "reproducciones",
            formatCount(s.uniqueTracks.toLong()) to "canciones distintas",
            formatCount(s.newTracks.toLong()) to "nuevas para ti",
            formatCount(s.uniqueArtists.toLong()) to "artistas",
            formatPercent(s.completionRate) to "completas",
            formatListen(s.avgDailyMs) to "por día con música",
            "${s.activeDays} de ${s.days}" to "días con música",
            "${s.bestStreak} días" to "mejor racha",
            "${s.sessions}" to "sesiones",
            formatListen(s.avgSessionMs) to "por sesión",
            formatListen(s.longestSessionMs) to "sesión más larga",
            (s.bestDay?.let { (d, _) -> "${d.dayOfMonth} ${MONTHS_SHORT[d.monthNumber - 1].lowercase()}" } ?: "—") to "mejor día",
        )
        Column(verticalArrangement = Arrangement.spacedBy(AoiSpace.s4)) {
            facts.chunked(4).forEach { row -> Row { row.forEach { (v, l) -> MiniStat(v, l, Modifier.weight(1f)) } } }
        }
    }
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s6)) {
            Column(Modifier.weight(1.6f)) { SectionTitle("Cuándo escuchas", "ヒートマップ"); Spacer(Modifier.height(10.dp)); Heatmap(s.heat) }
            Column(Modifier.weight(1f)) { SectionTitle("Por día", "曜日"); Spacer(Modifier.height(14.dp)); WeekdayBars(s.byWeekday, 1f) }
        }
    }
    item {
        val ctl = LocalController.current
        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s6)) {
            TopList("Canciones", "トップ曲", s.topTracks, Modifier.weight(1f), showArt = true) { r ->
                r.trackId?.let { id -> ctl.playTrack(id, s.topTracks.mapNotNull { it.trackId }) }
            }
            TopList("Artistas", "トップアーティスト", s.topArtists, Modifier.weight(1f)) { r -> ctl.ui.go(Screen.ArtistDetail(r.key)) }
        }
    }
    item {
        val ctl = LocalController.current
        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s6)) {
            TopList("Álbumes", "トップアルバム", s.topAlbums, Modifier.weight(1f)) { r ->
                ctl.tracks.firstOrNull { it.albumName == r.key }?.let { ctl.ui.go(Screen.AlbumDetail(it.albumKey)) }
            }
            TopList("Géneros", "トップジャンル", s.topGenres, Modifier.weight(1f)) { r -> ctl.ui.go(Screen.GenreDetail(r.key)) }
        }
    }
    item {
        val ctl = LocalController.current
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                "Reiniciar estadísticas…", style = AoiText.caption,
                modifier = Modifier.clickable { ctl.ui.dialog = com.aoimelody.core.DialogState.ResetStats }.handCursor().padding(8.dp),
            )
        }
    }
}

private val WEEKDAYS_LONG = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")

/** Accesos a los «Rebobinados» del mes en curso (o el último con datos) y del año. */
@Composable
private fun RecapShortcuts() {
    val ctl = LocalController.current
    val (months, years) = remember(ctl.events) { Recaps.available(ctl.events) }
    if (months.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
        val m = months.first()
        RecapBanner("Rebobinado de ${m.label.lowercase().replaceFirstChar { it.uppercase() }}", Icons.Rounded.CalendarMonth, Modifier.weight(1f)) {
            ctl.ui.go(Screen.Recap(m.year, m.month))
        }
        val y = years.first()
        RecapBanner("Rebobinado ${y.year}", Icons.Rounded.AutoAwesome, Modifier.weight(1f)) {
            ctl.ui.go(Screen.Recap(y.year, null))
        }
    }
}

@Composable
private fun RecapBanner(title: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAoi.current
    val shape = RoundedCornerShape(AoiRadius.lg)
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val lift by animateFloatAsState(if (hovered) 1f else 0f, tween(180))
    Row(
        modifier.graphicsLayer { translationY = -3f * lift }.clip(shape)
            .background(Brush.linearGradient(listOf(c.aoi.copy(alpha = 0.55f + 0.15f * lift), c.secondary.copy(alpha = 0.35f + 0.15f * lift))))
            .border(1.dp, c.aoiInk.copy(alpha = 0.35f), shape)
            .hoverable(src).clickable(interactionSource = src, indication = null, onClick = onClick).handCursor()
            .padding(AoiSpace.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, size = 48.dp)
        Spacer(Modifier.width(AoiSpace.s3))
        Text(title, style = AoiText.heading, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = c.aoiInk, modifier = Modifier.size(20.dp).graphicsLayer { translationX = 4f * lift })
    }
}

@Composable
private fun MiniStat(value: String, label: String, modifier: Modifier) {
    Column(modifier) {
        Text(value, style = AoiText.heading.copy(fontFeatureSettings = "tnum"), maxLines = 1)
        Text(label, style = AoiText.caption)
    }
}

@Composable
internal fun InsightCard(i: Insight, modifier: Modifier) {
    val c = LocalAoi.current
    GlassCard(modifier, corner = AoiRadius.md, padding = AoiSpace.s4) {
        Row(verticalAlignment = Alignment.Top) {
            IconTile(insightIcon(i.icon), size = 36.dp)
            Spacer(Modifier.width(AoiSpace.s3))
            Column(Modifier.weight(1f)) {
                Text(i.title, style = AoiText.bodyStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(i.body, style = AoiText.meta.copy(color = c.text2))
            }
        }
    }
}

internal fun insightIcon(key: String): ImageVector = when (key) {
    "movie" -> Icons.Rounded.Movie
    "time" -> Icons.Rounded.Schedule
    "artist" -> Icons.Rounded.Mic
    "discover" -> Icons.Rounded.Explore
    "session" -> Icons.Rounded.Headphones
    "skip" -> Icons.Rounded.SkipNext
    "daypart" -> Icons.Rounded.WbTwilight
    "up" -> Icons.Rounded.TrendingUp
    "down" -> Icons.Rounded.TrendingDown
    else -> Icons.Rounded.AutoAwesome
}

/** Barra segmentada de las cuatro franjas del día, con leyenda. */
@Composable
internal fun DaypartBar(parts: LongArray, grow: Float) {
    val c = LocalAoi.current
    val total = parts.sum().coerceAtLeast(1L)
    val cols = listOf(c.aoiInk.copy(alpha = 0.95f), c.secondary, c.aoi, c.aoiInk.copy(alpha = 0.55f))
    Row(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(c.text.copy(alpha = 0.06f))) {
        parts.forEachIndexed { i, v ->
            val f = v.toFloat() / total * grow
            if (f > 0f) Box(Modifier.weight(f).fillMaxHeight().background(cols[i]))
        }
        val rest = 1f - grow
        if (rest > 0.001f) Spacer(Modifier.weight(rest))
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s4)) {
        parts.forEachIndexed { i, v ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(cols[i]))
                Spacer(Modifier.width(5.dp))
                Text("${DAYPARTS[i]} ${(v * 100 / total)}%", style = AoiText.caption)
            }
        }
    }
}

@Composable
private fun WeekdayBars(values: LongArray, grow: Float) {
    val c = LocalAoi.current
    val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val best = values.indices.maxByOrNull { values[it] } ?: 0
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        values.forEachIndexed { i, v ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(WEEKDAYS_SHORT[i], style = AoiText.caption.copy(fontWeight = if (i == best) FontWeight.Bold else FontWeight.Normal), modifier = Modifier.width(34.dp))
                Box(Modifier.weight(1f).height(12.dp).clip(CircleShape).background(c.text.copy(alpha = 0.05f))) {
                    val f = (v.toFloat() / max * grow).coerceIn(0f, 1f)
                    if (f > 0f) Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(CircleShape)
                        .background(if (i == best) Brush.horizontalGradient(listOf(c.aoiInk, c.secondary)) else SolidColor(c.aoi.copy(alpha = 0.7f))))
                }
                Text(formatListen(v), style = AoiText.caption, modifier = Modifier.width(64.dp).padding(start = 8.dp), maxLines = 1)
            }
        }
    }
}

@Composable
internal fun DailyChart(daily: List<Pair<LocalDate, Long>>, grow: Float, labels: List<String>? = null) {
    val c = LocalAoi.current
    val values = daily.map { it.second }
    val max = (values.maxOrNull() ?: 0L).coerceAtLeast(60_000L)
    val active = values.filter { it > 0 }
    val avg = if (active.isEmpty()) 0L else active.sum() / active.size
    var hover by remember { mutableStateOf<Int?>(null) }
    var width by remember { mutableStateOf(1f) }
    Column {
        Box(Modifier.fillMaxWidth().height(22.dp)) {
            val h = hover
            if (h != null && h in daily.indices) {
                val (d, v) = daily[h]
                Text(
                    "${d.dayOfMonth} ${MONTHS_SHORT[d.monthNumber - 1].lowercase()} · ${if (v > 0) formatListen(v) else "sin música"}",
                    style = AoiText.label.copy(color = c.aoiInk),
                )
            } else {
                Text("Máximo ${formatListen(max)} · media ${formatListen(avg)}", style = AoiText.caption)
            }
        }
        Canvas(
            Modifier.fillMaxWidth().height(160.dp).pointerInput(values.size) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent()
                        val pos = e.changes.firstOrNull()?.position
                        hover = if (e.type == PointerEventType.Exit || pos == null) null
                        else (pos.x / (size.width.toFloat() / values.size.coerceAtLeast(1))).toInt().coerceIn(0, values.lastIndex)
                    }
                }
            },
        ) {
            width = size.width
            val n = values.size.coerceAtLeast(1)
            val slot = size.width / n
            val bw = (slot * 0.62f).coerceAtMost(28f)
            for (gl in 1..3) {
                val y = size.height * (1 - gl / 4f)
                drawLine(c.text.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1f)
            }
            values.forEachIndexed { i, v ->
                val h = (v.toFloat() / max) * (size.height - 4f) * grow
                val x = i * slot + (slot - bw) / 2
                val hovered = hover == i
                if (v > 0) {
                    drawRoundRect(
                        Brush.verticalGradient(
                            if (hovered) listOf(c.aoiInk, c.aoiInk) else listOf(c.secondary, c.primary),
                            startY = size.height - h, endY = size.height,
                        ),
                        Offset(x, size.height - h), Size(bw, h), CornerRadius(bw / 2.5f),
                        alpha = if (hover == null || hovered) 1f else 0.55f,
                    )
                } else {
                    drawRoundRect(c.text.copy(alpha = 0.07f), Offset(x, size.height - 4f), Size(bw, 4f), CornerRadius(2f))
                }
            }
            if (avg > 0) {
                val y = size.height - (avg.toFloat() / max) * (size.height - 4f) * grow
                drawLine(
                    c.aoiInk.copy(alpha = 0.7f), Offset(0f, y), Offset(size.width, y), 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        val lbls = labels ?: daily.map { it.first.dayOfMonth.toString() }
        Row(Modifier.fillMaxWidth()) {
            val step = if (lbls.size > 14) 5 else 1
            lbls.forEachIndexed { i, l ->
                Text(if (i % step == 0 || i == lbls.lastIndex) l else "", fontSize = 10.sp, color = c.text3, modifier = Modifier.weight(1f), maxLines = 1)
            }
        }
    }
}

@Composable
private fun Heatmap(heat: Array<LongArray>) {
    val c = LocalAoi.current
    val max = heat.maxOf { row -> row.maxOrNull() ?: 0L }.coerceAtLeast(1L)
    var hover by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            hover?.let { (d, h) -> "${WEEKDAYS_LONG[d].replaceFirstChar { it.uppercase() }} de $h:00 a ${h + 1}:00 · ${formatListen(heat[d][h])}" }
                ?: "",
            style = if (hover != null) AoiText.label.copy(color = c.aoiInk) else AoiText.caption,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        for (d in 0 until 7) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(WEEKDAYS_SHORT[d], fontSize = 10.sp, color = c.text3, modifier = Modifier.width(34.dp))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (h in 0 until 24) {
                        val v = heat[d][h]
                        val f = (v.toFloat() / max)
                        val cell = d to h
                        Box(
                            Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(AoiRadius.xs))
                                .background(if (v == 0L) c.text.copy(alpha = 0.05f) else lerpC(c.primary.copy(alpha = 0.25f), c.secondary, f))
                                .then(if (hover == cell) Modifier.border(1.5.dp, c.aoiInk, RoundedCornerShape(AoiRadius.xs)) else Modifier)
                                .pointerInput(cell) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val e = awaitPointerEvent()
                                            if (e.type == PointerEventType.Enter) hover = cell
                                            if (e.type == PointerEventType.Exit && hover == cell) hover = null
                                        }
                                    }
                                },
                        )
                    }
                }
            }
        }
        Row(Modifier.padding(start = 34.dp)) {
            listOf("0h", "6h", "12h", "18h", "23h").forEachIndexed { i, l ->
                Text(l, fontSize = 10.sp, color = c.text3, modifier = Modifier.weight(if (i == 4) 0.5f else 1f))
            }
        }
    }
}

private fun lerpC(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(a.red + (b.red - a.red) * f, a.green + (b.green - a.green) * f, a.blue + (b.blue - a.blue) * f, a.alpha + (b.alpha - a.alpha) * f)
}

@Composable
private fun TopList(title: String, jp: String, items: List<Ranked>, modifier: Modifier, showArt: Boolean = false, onClick: (Ranked) -> Unit) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    Column(modifier) {
        SectionTitle(title, jp)
        Spacer(Modifier.height(10.dp))
        if (items.isEmpty()) Text("Sin datos todavía", fontSize = 13.sp, color = c.text3)
        val maxMs = items.maxOfOrNull { it.ms }?.coerceAtLeast(1L) ?: 1L
        items.take(8).forEachIndexed { i, r ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.md)).clickable { onClick(r) }.handCursor().padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${i + 1}", fontSize = 15.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(26.dp),
                    color = when (i) { 0 -> c.gold; 1 -> c.text2; 2 -> c.secondary; else -> c.text3 },
                )
                if (showArt) {
                    val t = r.trackId?.let { ctl.trackById[it] }
                    Artwork(t?.artPath, t?.albumKey ?: r.key, Modifier.size(36.dp), RoundedCornerShape(AoiRadius.sm), sizePx = 96, iconSize = 14.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(r.key, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (r.sub.isNotBlank()) Text(r.sub, fontSize = 11.sp, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    ProgressLine(r.ms.toFloat() / maxMs, Modifier.fillMaxWidth().padding(top = 4.dp), height = 4.dp)
                }
                Spacer(Modifier.width(10.dp))
                Text(formatListen(r.ms), style = AoiText.caption)
            }
        }
    }
}

/** Icono de cada personalidad musical (la clave es el emoji que devuelve StatsEngine). */
internal fun personalityIcon(kind: String): ImageVector = when (kind) {
    "🌱" -> Icons.Rounded.Spa
    "🦉" -> Icons.Rounded.Bedtime
    "🌅" -> Icons.Rounded.WbTwilight
    "☀️" -> Icons.Rounded.WbSunny
    "🌇" -> Icons.Rounded.WbTwilight
    else -> Icons.Rounded.NightsStay
}
