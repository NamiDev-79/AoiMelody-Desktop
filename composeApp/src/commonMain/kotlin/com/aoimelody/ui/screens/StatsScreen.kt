package com.aoimelody.ui.screens

import kotlinx.datetime.LocalDate
import com.aoimelody.ui.theme.AoiLook
import com.aoimelody.core.MONTHS_SHORT
import com.aoimelody.core.MONTHS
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
import com.aoimelody.ui.components.glassSurface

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
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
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
import com.aoimelody.ui.components.PageHeader
import com.aoimelody.ui.components.ProgressLine
import com.aoimelody.ui.components.SectionTitle
import com.aoimelody.ui.components.StatTile
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.aoiShadow2
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.components.cleanCopy
import com.aoimelody.ui.components.hasJapanese
import com.aoimelody.ui.components.trackTitleStyle
import com.aoimelody.ui.components.Artwork
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.CalendarMonth
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.LocalAoiFonts

@Composable
fun StatsScreen() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    var period by remember { mutableStateOf(1) } // 0 = 7 días, 1 = 30 días, 2 = 12 meses, 3 = siempre
    val days = when (period) { 0 -> 7; 1 -> 30; 2 -> 365; else -> null }
    val s = remember(ctl.events, period) { StatsEngine.compute(ctl.events, days) }
    val prev = remember(ctl.events, period) { if (days == null) null else StatsEngine.previous(ctl.events, s) }
    val insights = remember(s, prev) { StatsEngine.insights(s, prev) }
    // Las cifras y gráficas «crecen» al entrar y al cambiar de periodo.
    val grow = remember { Animatable(0f) }
    LaunchedEffect(period) { grow.snapTo(0f); grow.animateTo(1f, tween(if (AoiLook.reduceMotion || AoiLook.economy) 0 else 900, easing = FastOutSlowInEasing)) }
    val g = grow.value
    val prevLabel = when (period) { 0 -> "vs 7 días anteriores"; 1 -> "vs 30 días anteriores"; 2 -> "vs año anterior"; else -> "" }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(32.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            PageHeader("Estadísticas", "統計 · STATS", "Tu historia musical en números, explicada") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("7 días", "30 días", "12 meses", "Siempre").forEachIndexed { i, l -> Chip(l, period == i, { period = i }) }
                }
            }
        }
        // Rebobinados: accesos al resumen del mes y del año
        item { RecapShortcuts() }
        if (s.plays == 0 && s.totalMs == 0L) {
            item { EmptyState("", "Aún no hay datos en este periodo", "Escucha algunas canciones y vuelve aquí para ver tus estadísticas") }
            return@LazyColumn
        }
        // KPIs con comparativa y explicación
        item {
            Column(verticalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                    KpiTile(Icons.Rounded.Schedule, "Tiempo escuchado", formatListen((s.totalMs * g).toLong()), "Suma de todo lo que sonó",
                        prev?.let { delta(s.totalMs, it.totalMs) }, prevLabel, Modifier.weight(1f))
                    KpiTile(Icons.Rounded.PlayArrow, "Reproducciones", formatCount((s.plays * g).toLong()), "Veces que pusiste una canción",
                        prev?.let { delta(s.plays.toLong(), it.plays.toLong()) }, prevLabel, Modifier.weight(1f))
                    KpiTile(Icons.Rounded.MusicNote, "Canciones distintas", formatCount((s.uniqueTracks * g).toLong()), "${s.newTracks} eran nuevas para ti",
                        prev?.let { delta(s.uniqueTracks.toLong(), it.uniqueTracks.toLong()) }, prevLabel, Modifier.weight(1f))
                    KpiTile(Icons.Rounded.Mic, "Artistas", formatCount((s.uniqueArtists * g).toLong()), "${s.newArtists} descubiertos en el periodo",
                        prev?.let { delta(s.uniqueArtists.toLong(), it.uniqueArtists.toLong()) }, prevLabel, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                    KpiTile(Icons.Rounded.LocalFireDepartment, "Racha actual", "${s.currentStreak} días", "Días seguidos con 1 min o más · mejor: ${s.bestStreak}", null, "", Modifier.weight(1f))
                    KpiTile(Icons.Rounded.CalendarToday, "Media por día activo", formatListen((s.avgDailyMs * g).toLong()), "Escuchaste ${s.activeDays} de ${s.days} días",
                        prev?.let { delta(s.avgDailyMs, it.avgDailyMs) }, prevLabel, Modifier.weight(1f))
                    KpiTile(Icons.Rounded.CheckCircle, "Canciones completas", formatPercent(s.completionRate * g), "El resto las cambiaste antes del final", null, "", Modifier.weight(1f))
                    KpiTile(Icons.Rounded.AccessTime, "Hora favorita", "${s.peakHour}:00", "Y tu día fuerte es el ${WEEKDAYS_LONG[s.favoriteWeekday]}", null, "", Modifier.weight(1f))
                }
            }
        }
        // Personalidad + franjas del día
        item {
            val (kind, text) = StatsEngine.personality(s)
            GlassCard(Modifier.fillMaxWidth(), padding = AoiSpace.s5) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(personalityIcon(kind), size = 56.dp)
                    Spacer(Modifier.width(AoiSpace.s4))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("Tu personalidad musical", style = AoiText.label.copy(color = c.inkMuted))
                            Spacer(Modifier.width(AoiSpace.s2))
                            if (com.aoimelody.ui.theme.AoiLook.showJapanese) Text("音楽タイプ", style = AoiText.jaCaption)
                        }
                        Text(text.cleanCopy(), style = AoiText.title)
                        Text("Se decide por la hora a la que más escuchas.", style = AoiText.meta)
                    }
                }
                Spacer(Modifier.height(AoiSpace.s4))
                DaypartBar(s.dayparts, g)
            }
        }
        // Datos curiosos
        if (insights.isNotEmpty()) item {
            Column {
                SectionTitle("Datos curiosos", "豆知識")
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                    insights.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                            row.forEach { InsightCard(it, Modifier.weight(1f)) }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        // Gráfica diaria
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle("Actividad diaria", "毎日")
                Text("Pasa el ratón por una barra para ver el día. La línea discontinua es tu media en días con música.", style = AoiText.meta)
                Spacer(Modifier.height(14.dp))
                DailyChart(s.daily, g)
            }
        }
        // Heatmap + por día de la semana
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                GlassCard(Modifier.weight(1.6f)) {
                    SectionTitle("Cuándo escuchas", "ヒートマップ")
                    Text("Cada casilla es una hora de un día de la semana: cuanto más intensa, más música.", style = AoiText.meta)
                    Spacer(Modifier.height(14.dp))
                    Heatmap(s.heat)
                }
                GlassCard(Modifier.weight(1f)) {
                    SectionTitle("Por día", "曜日")
                    Text("Tiempo total de cada día de la semana.", style = AoiText.meta)
                    Spacer(Modifier.height(14.dp))
                    WeekdayBars(s.byWeekday, g)
                }
            }
        }
        // Descubrimiento y sesiones
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                GlassCard(Modifier.weight(1f)) {
                    SectionTitle("Descubrir o repetir", "発見")
                    Text("Qué parte de tus canciones era nueva para ti en este periodo.", style = AoiText.meta)
                    Spacer(Modifier.height(14.dp))
                    BalanceBar(s.discoveryRate * g, "Nuevas · ${s.newTracks}", "Conocidas · ${s.uniqueTracks - s.newTracks}")
                    Spacer(Modifier.height(10.dp))
                    Text(
                        when {
                            s.discoveryRate >= 0.6f -> "Eres de explorar: más de la mitad de lo que suena es nuevo."
                            s.discoveryRate >= 0.3f -> "Equilibrio: mezclas descubrimientos con tus clásicas."
                            else -> "Fidelidad: tus canciones de siempre llevan la voz cantante."
                        },
                        style = AoiText.body,
                    )
                }
                GlassCard(Modifier.weight(1f)) {
                    SectionTitle("Sesiones", "セッション")
                    Text("Una sesión son escuchas seguidas; termina tras 20 minutos de silencio.", style = AoiText.meta)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s4)) {
                        MiniStat("${s.sessions}", "sesiones", Modifier.weight(1f))
                        MiniStat(formatListen(s.avgSessionMs), "de media", Modifier.weight(1f))
                        MiniStat(formatListen(s.longestSessionMs), "la más larga", Modifier.weight(1f))
                    }
                    s.bestDay?.let { (d, ms) ->
                        Spacer(Modifier.height(10.dp))
                        Text("Tu mejor día fue el ${d.dayOfMonth} de ${MONTHS[d.monthNumber - 1]}: ${formatListen(ms)} de música.", style = AoiText.body)
                    }
                }
            }
        }
        // Tops
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                TopList("Top canciones", "トップ曲", s.topTracks, s.totalMs, Modifier.weight(1f), showArt = true) { r ->
                    r.trackId?.let { id -> ctl.playTrack(id, s.topTracks.mapNotNull { it.trackId }) }
                }
                TopList("Top artistas", "トップアーティスト", s.topArtists, s.totalMs, Modifier.weight(1f)) { r -> ctl.ui.go(Screen.ArtistDetail(r.key)) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                TopList("Top álbumes", "トップアルバム", s.topAlbums, s.totalMs, Modifier.weight(1f)) { r ->
                    ctl.tracks.firstOrNull { it.albumName == r.key }?.let { ctl.ui.go(Screen.AlbumDetail(it.albumKey)) }
                }
                TopList("Top géneros", "トップジャンル", s.topGenres, s.totalMs, Modifier.weight(1f)) { r -> ctl.ui.go(Screen.GenreDetail(r.key)) }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "Reiniciar estadísticas…", fontSize = 12.sp, color = c.text3,
                    modifier = Modifier.clickable { ctl.ui.dialog = com.aoimelody.core.DialogState.ResetStats }.handCursor().padding(8.dp),
                )
            }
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
        RecapBanner("Rebobinado de ${m.label.lowercase().replaceFirstChar { it.uppercase() }}", "Tu mes en música, en diapositivas", Icons.Rounded.CalendarMonth, Modifier.weight(1f)) {
            ctl.ui.go(Screen.Recap(m.year, m.month))
        }
        val y = years.first()
        RecapBanner("Rebobinado ${y.year}", "Tu año: artistas, canciones y momentos", Icons.Rounded.AutoAwesome, Modifier.weight(1f)) {
            ctl.ui.go(Screen.Recap(y.year, null))
        }
    }
}

@Composable
private fun RecapBanner(title: String, sub: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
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
        Column(Modifier.weight(1f)) {
            Text(title, style = AoiText.heading, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = AoiText.meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = c.aoiInk, modifier = Modifier.size(20.dp).graphicsLayer { translationX = 4f * lift })
    }
}

/** KPI con explicación breve y variación frente al periodo anterior. */
@Composable
private fun KpiTile(icon: ImageVector, label: String, value: String, help: String, change: Float?, changeLabel: String, modifier: Modifier) {
    val c = LocalAoi.current
    GlassCard(modifier, corner = AoiRadius.md, padding = AoiSpace.s4) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = c.aoiInk, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = AoiText.label.copy(color = c.inkMuted), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(AoiSpace.s1))
        Text(value, style = AoiText.stat.copy(fontSize = 27.sp, lineHeight = 32.sp, fontFeatureSettings = "tnum"), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (change != null) {
            val up = change >= 0f
            val pct = (kotlin.math.abs(change) * 100).toInt()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (up) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown, null, tint = if (up) c.aoiInk else c.inkMuted, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("${if (up) "+" else "−"}$pct% $changeLabel", style = AoiText.caption.copy(color = if (up) c.aoiInk else c.inkMuted, fontWeight = FontWeight.SemiBold), maxLines = 1)
            }
        }
        Text(help, style = AoiText.caption, maxLines = 2, overflow = TextOverflow.Ellipsis)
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

/** Barra de dos partes (p. ej. nuevas frente a conocidas). */
@Composable
private fun BalanceBar(fraction: Float, left: String, right: String) {
    val c = LocalAoi.current
    val f = fraction.coerceIn(0f, 1f)
    Row(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(c.aoi.copy(alpha = 0.25f))) {
        if (f > 0f) Box(Modifier.weight(f).fillMaxHeight().background(Brush.horizontalGradient(listOf(c.aoiInk, c.secondary))))
        if (f < 1f) Spacer(Modifier.weight(1f - f))
    }
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth()) {
        Text(left, style = AoiText.caption.copy(color = c.aoiInk, fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
        Text(right, style = AoiText.caption)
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
                ?: "Pasa el ratón por una casilla",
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

@Suppress("unused")
@Composable
private fun HourChart(byHour: LongArray) {
    val c = LocalAoi.current
    val max = (byHour.maxOrNull() ?: 0L).coerceAtLeast(1L)
    Canvas(Modifier.fillMaxWidth().height(170.dp)) {
        val cx = size.width / 2
        val cy = size.height / 2
        val r0 = size.minDimension * 0.18f
        val r1 = size.minDimension * 0.48f
        drawCircle(c.text.copy(alpha = 0.06f), r0, Offset(cx, cy))
        for (h in 0 until 24) {
            val ang = (h / 24f) * 2 * kotlin.math.PI - kotlin.math.PI / 2
            val len = r0 + (r1 - r0) * (byHour[h].toFloat() / max).coerceAtLeast(0.03f)
            val cos = kotlin.math.cos(ang).toFloat()
            val sin = kotlin.math.sin(ang).toFloat()
            drawLine(
                Brush.linearGradient(listOf(c.primary, c.secondary), Offset(cx + cos * r0, cy + sin * r0), Offset(cx + cos * len, cy + sin * len)),
                Offset(cx + cos * r0, cy + sin * r0), Offset(cx + cos * len, cy + sin * len),
                strokeWidth = 7f, cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun TopList(title: String, jp: String, items: List<Ranked>, totalMs: Long, modifier: Modifier, showArt: Boolean = false, onClick: (Ranked) -> Unit) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    GlassCard(modifier) {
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
                Column(horizontalAlignment = Alignment.End) {
                    Text("${r.plays}×", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.text)
                    Text("${formatListen(r.ms)} · ${(r.ms * 100 / totalMs.coerceAtLeast(1))}%", fontSize = 10.sp, color = c.text3)
                }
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
