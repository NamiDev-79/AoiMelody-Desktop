package com.aoimelody.ui.screens

import com.aoimelody.ui.components.pingPong
import com.aoimelody.ui.components.rememberLoopMillis
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.Ranked
import com.aoimelody.core.Recap
import com.aoimelody.core.RecapPeriod
import com.aoimelody.core.Recaps
import com.aoimelody.core.Screen
import com.aoimelody.core.StatsEngine
import com.aoimelody.core.formatCount
import com.aoimelody.core.formatListen
import com.aoimelody.core.localDate
import com.aoimelody.ui.components.Artwork
import com.aoimelody.ui.components.Chip
import com.aoimelody.ui.components.EmptyState
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.GradientButton
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.IconTile
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.cleanCopy
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.theme.AoiLook
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape

/**
 * «Rebobinado» (振り返り): resumen de un mes o de un año contado en diapositivas, con
 * cifras que crecen, rankings que entran escalonados y comparativa con el periodo anterior.
 * Se avanza con las flechas de la pantalla o del teclado.
 */
@Composable
fun RecapScreen(year: Int, month: Int?) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    var period by remember(year, month) { mutableStateOf(RecapPeriod(year, month)) }
    val (months, years) = remember(ctl.events) { Recaps.available(ctl.events) }
    val recap = remember(ctl.events, period) { Recaps.build(ctl.events, period) }
    val slides = remember(recap) { slidesFor(recap) }
    var index by remember(period) { mutableIntStateOf(0) }
    var forward by remember { mutableStateOf(true) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        ctl.noteRecapOpened()
        runCatching { focus.requestFocus() }
    }
    fun go(to: Int) {
        val t = to.coerceIn(0, slides.lastIndex)
        if (t == index) return
        forward = t > index
        index = t
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 24.dp)
            .focusRequester(focus).focusable()
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (e.key) {
                    Key.DirectionRight, Key.Spacebar -> { go(index + 1); true }
                    Key.DirectionLeft -> { go(index - 1); true }
                    else -> false
                }
            },
    ) {
        // Cabecera: volver, título y selector de periodo
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Icons.AutoMirrored.Rounded.ArrowBack, { ctl.ui.go(Screen.Stats) }, description = "Volver a estadísticas")
            Spacer(Modifier.width(AoiSpace.s2))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Rebobinado", style = AoiText.titleLg)
                    Spacer(Modifier.width(AoiSpace.s3))
                    if (AoiLook.showJapanese) Text("振り返り", style = AoiText.jaCaption.copy(fontSize = 13.sp), modifier = Modifier.padding(bottom = 6.dp))
                }
                Text("Tu ${if (period.month == null) "año" else "mes"} en música · usa ← → para avanzar", style = AoiText.meta)
            }
        }
        Spacer(Modifier.height(AoiSpace.s3))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(years, key = { "y${it.year}" }) { y -> Chip("Año ${y.year}", period == y, { period = y }) }
            items(months.take(18), key = { "m${it.year}-${it.month}" }) { m -> Chip(m.label, period == m, { period = m }) }
        }
        Spacer(Modifier.height(AoiSpace.s4))

        if (recap.summary.plays == 0) {
            EmptyState("", "Sin música en ${period.label}", "Elige otro periodo para rebobinar.")
            return@Column
        }

        // Escenario
        val shape = RoundedCornerShape(AoiRadius.xl)
        Box(
            Modifier.weight(1f).fillMaxWidth().clip(shape).border(1.dp, c.aoiInk.copy(alpha = 0.25f), shape),
        ) {
            StageBackground(index)
            AnimatedContent(
                targetState = index,
                transitionSpec = {
                    val dir = if (forward) 1 else -1
                    (slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { it / 6 * dir } + fadeIn(tween(320)))
                        .togetherWith(slideOutHorizontally(tween(320)) { -it / 8 * dir } + fadeOut(tween(220)))
                },
                modifier = Modifier.fillMaxSize(),
                label = "recap-slide",
            ) { i ->
                Box(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 36.dp), contentAlignment = Alignment.Center) {
                    slides.getOrNull(i)?.invoke(recap)
                }
            }
            // Zonas laterales: clic para retroceder / avanzar
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.width(56.dp).fillMaxHeight().clickable(enabled = index > 0) { go(index - 1) }, contentAlignment = Alignment.Center) {
                    if (index > 0) Icon(Icons.Rounded.ChevronLeft, "Anterior", tint = c.aoiInk.copy(alpha = 0.6f), modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.width(56.dp).fillMaxHeight().clickable(enabled = index < slides.lastIndex) { go(index + 1) }, contentAlignment = Alignment.Center) {
                    if (index < slides.lastIndex) Icon(Icons.Rounded.ChevronRight, "Siguiente", tint = c.aoiInk.copy(alpha = 0.6f), modifier = Modifier.size(32.dp))
                }
            }
        }
        Spacer(Modifier.height(AoiSpace.s3))
        // Progreso: segmentos como en las historias
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            slides.indices.forEach { i ->
                Box(
                    Modifier.weight(1f).height(5.dp).clip(CircleShape)
                        .background(if (i <= index) c.aoiInk else c.text.copy(alpha = 0.12f))
                        .clickable { go(i) }.handCursor(),
                )
            }
        }
    }
}

private typealias Slide = @Composable (Recap) -> Unit

private fun slidesFor(r: Recap): List<Slide> = buildList {
    add { IntroSlide(it) }
    if (r.summary.topArtists.isNotEmpty()) add { TopArtistSlide(it) }
    if (r.summary.topTracks.isNotEmpty()) add { TopTrackSlide(it) }
    if (r.summary.topTracks.size >= 3) add { RankingSlide(it, songs = true) }
    if (r.summary.topArtists.size >= 3) add { RankingSlide(it, songs = false) }
    if (r.summary.topGenres.any { g -> g.key != "—" }) add { GenresSlide(it) }
    add { RhythmSlide(it) }
    add { DiscoverySlide(it) }
    add { PersonalitySlide(it) }
    add { OutroSlide(it) }
}

// ───────────────────────── Piezas comunes ─────────────────────────

/** Fondo del escenario: dos manchas de color que derivan muy despacio (quietas con «reducir movimiento»). */
@Composable
private fun StageBackground(index: Int) {
    val c = LocalAoi.current
    val still = AoiLook.reduceMotion
    val clock = rememberLoopMillis(!still, 24)
    val shift = (index % 4) * 0.18f
    Canvas(Modifier.fillMaxSize()) {
        val t = if (still) 0.5f else pingPong(clock.longValue, 14_000, eased = false)
        drawRect(Brush.linearGradient(listOf(c.aoi.copy(alpha = 0.32f), c.surfaceSunken.copy(alpha = 0.55f), c.secondary.copy(alpha = 0.22f))))
        val r = size.minDimension * 0.55f
        val a = Offset(size.width * (0.15f + 0.2f * t + shift), size.height * 0.25f)
        val b = Offset(size.width * (0.85f - 0.25f * t), size.height * 0.8f)
        drawCircle(Brush.radialGradient(listOf(c.aoiInk.copy(alpha = 0.16f), c.aoiInk.copy(alpha = 0f)), a, r), r, a)
        drawCircle(Brush.radialGradient(listOf(c.secondary.copy(alpha = 0.2f), c.secondary.copy(alpha = 0f)), b, r * 0.9f), r * 0.9f, b)
    }
}

/** 0→1 al aparecer la diapositiva (con [delayMs] para escalonar). */
@Composable
private fun appear(delayMs: Int = 0, durationMs: Int = 700): Float {
    val a = remember { Animatable(if (AoiLook.reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!AoiLook.reduceMotion) {
            kotlinx.coroutines.delay(delayMs.toLong())
            a.animateTo(1f, tween(durationMs, easing = FastOutSlowInEasing))
        }
    }
    return a.value
}

private fun Modifier.rise(p: Float): Modifier = graphicsLayer { alpha = p; translationY = (1f - p) * 28f }

@Composable
private fun Overline(text: String) {
    val c = LocalAoi.current
    Text(text.uppercase(), style = AoiText.overline.copy(color = c.aoiInk, letterSpacing = 2.sp))
}

@Composable
private fun Big(text: String, size: Int = 64) {
    Text(
        text, style = AoiText.stat.copy(fontSize = size.sp, lineHeight = (size * 1.1f).sp, fontFeatureSettings = "tnum"),
        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
    )
}

private fun Recap.what(): String = if (period.month == null) "año" else "mes"
private fun Recap.whatPrev(): String = if (period.month == null) "el año pasado" else "el mes pasado"

@Composable
private fun artistArt(name: String): String? {
    val ctl = LocalController.current
    return remember(name, ctl.tracks) { ctl.tracks.firstOrNull { it.artistName.equals(name, true) && it.artPath != null }?.artPath }
}

// ───────────────────────── Diapositivas ─────────────────────────

@Composable
private fun IntroSlide(r: Recap) {
    val s = r.summary
    val p0 = appear()
    val p1 = appear(350)
    val p2 = appear(700)
    val minutes = s.totalMs / 60_000
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.rise(p0)) { Overline("Rebobinado · ${r.period.label}") }
        Spacer(Modifier.height(AoiSpace.s4))
        Big(formatCount((minutes * p1).toLong()), 96)
        Text("minutos de música este ${r.what()}", style = AoiText.title, modifier = Modifier.rise(p1))
        Spacer(Modifier.height(AoiSpace.s5))
        Row(Modifier.rise(p2), horizontalArrangement = Arrangement.spacedBy(AoiSpace.s5)) {
            Fact(formatListen(s.totalMs), "en total")
            Fact(formatCount(s.uniqueTracks.toLong()), "canciones distintas")
            Fact(formatCount(s.uniqueArtists.toLong()), "artistas")
            Fact("${s.activeDays}/${s.days}", "días con música")
        }
        r.prev?.let { prev ->
            val d = (s.totalMs - prev.totalMs).toFloat() / prev.totalMs.coerceAtLeast(1)
            Spacer(Modifier.height(AoiSpace.s4))
            Text(
                if (d >= 0) "Un ${(d * 100).toInt()}% más que ${r.whatPrev()}." else "Un ${(-d * 100).toInt()}% menos que ${r.whatPrev()}.",
                style = AoiText.body, modifier = Modifier.rise(p2),
            )
        }
    }
}

@Composable
private fun Fact(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = AoiText.heading.copy(fontSize = 22.sp, fontFeatureSettings = "tnum"))
        Text(label, style = AoiText.caption)
    }
}

@Composable
private fun TopArtistSlide(r: Recap) {
    val s = r.summary
    val a = s.topArtists.first()
    val p0 = appear()
    val p1 = appear(300)
    val p2 = appear(650)
    val art = artistArt(a.key)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.graphicsLayer { scaleX = 0.85f + 0.15f * p0; scaleY = 0.85f + 0.15f * p0; alpha = p0 }) {
            if (art != null) Artwork(art, a.key, Modifier.size(240.dp), CircleShape, sizePx = 512, iconSize = 64.dp)
            else IconTile(Icons.Rounded.Mic, size = 240.dp, shape = CircleShape)
        }
        Spacer(Modifier.width(48.dp))
        Column(Modifier.weight(1f, fill = false)) {
            Box(Modifier.rise(p1)) { Overline("Tu artista del ${r.what()}") }
            Spacer(Modifier.height(AoiSpace.s2))
            Text(a.key, style = AoiText.titleLg.copy(fontSize = 44.sp, lineHeight = 50.sp), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.rise(p1))
            Spacer(Modifier.height(AoiSpace.s3))
            Column(Modifier.rise(p2), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${formatListen(a.ms)} juntos · ${a.plays} reproducciones", style = AoiText.title)
                Text("Se llevó el ${(s.topArtistShare * 100).toInt()}% de todo lo que escuchaste.", style = AoiText.body)
                val prevTop = r.prev?.topArtists?.firstOrNull()?.key
                if (prevTop != null) Text(
                    if (prevTop.equals(a.key, true)) "Repite en lo más alto: también fue tu nº 1 ${r.whatPrev()}."
                    else "Le quita el trono a $prevTop, tu nº 1 ${r.whatPrev()}.",
                    style = AoiText.meta,
                )
            }
        }
    }
}

@Composable
private fun TopTrackSlide(r: Recap) {
    val ctl = LocalController.current
    val t = r.summary.topTracks.first()
    val track = t.trackId?.let { ctl.trackById[it] }
    val p0 = appear()
    val p1 = appear(300)
    val p2 = appear(650)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.graphicsLayer { rotationZ = -4f * (1f - p0); alpha = p0; scaleX = 0.9f + 0.1f * p0; scaleY = 0.9f + 0.1f * p0 }) {
            Artwork(track?.artPath, track?.albumKey ?: t.key, Modifier.size(260.dp), RoundedCornerShape(AoiRadius.lg), sizePx = 512, iconSize = 72.dp)
        }
        Spacer(Modifier.width(48.dp))
        Column(Modifier.weight(1f, fill = false)) {
            Box(Modifier.rise(p1)) { Overline("La canción del ${r.what()}") }
            Spacer(Modifier.height(AoiSpace.s2))
            Text(t.key, style = AoiText.titleLg.copy(fontSize = 40.sp, lineHeight = 46.sp), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.rise(p1))
            Text(t.sub, style = AoiText.title.copy(color = LocalAoi.current.inkMuted), modifier = Modifier.rise(p1))
            Spacer(Modifier.height(AoiSpace.s3))
            Column(Modifier.rise(p2)) {
                Text("La pusiste ${t.plays} veces: ${formatListen(t.ms)} en bucle.", style = AoiText.body)
                Spacer(Modifier.height(AoiSpace.s3))
                val id = t.trackId
                if (id != null) GradientButton("Escuchar ahora", { ctl.playTrack(id, r.summary.topTracks.mapNotNull { it.trackId }) }, icon = Icons.Rounded.PlayArrow)
            }
        }
    }
}

@Composable
private fun RankingSlide(r: Recap, songs: Boolean) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val list = (if (songs) r.summary.topTracks else r.summary.topArtists).take(5)
    val max = list.maxOf { it.ms }.coerceAtLeast(1L)
    Column(Modifier.fillMaxWidth(0.8f)) {
        val p0 = appear()
        Box(Modifier.rise(p0)) { Overline(if (songs) "Top 5 canciones" else "Top 5 artistas") }
        Spacer(Modifier.height(AoiSpace.s4))
        list.forEachIndexed { i, item ->
            val p = appear(150 + i * 140)
            Row(Modifier.fillMaxWidth().rise(p).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}", style = AoiText.stat.copy(fontSize = 30.sp, color = if (i == 0) c.aoiInk else c.inkMuted), modifier = Modifier.width(44.dp))
                val art = if (songs) item.trackId?.let { ctl.trackById[it]?.artPath } else artistArt(item.key)
                Artwork(art, item.key, Modifier.size(52.dp), if (songs) RoundedCornerShape(AoiRadius.sm) else CircleShape, sizePx = 128, iconSize = 18.dp)
                Spacer(Modifier.width(AoiSpace.s3))
                Column(Modifier.weight(1f)) {
                    Text(item.key, style = AoiText.heading, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(6.dp).clip(CircleShape).background(c.text.copy(alpha = 0.08f))) {
                        Box(Modifier.fillMaxWidth(item.ms.toFloat() / max * p).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(c.aoiInk, c.secondary))))
                    }
                }
                Spacer(Modifier.width(AoiSpace.s3))
                Column(horizontalAlignment = Alignment.End) {
                    Text("${item.plays}×", style = AoiText.bodyStrong)
                    Text(formatListen(item.ms), style = AoiText.caption)
                }
            }
        }
    }
}

@Composable
private fun GenresSlide(r: Recap) {
    val c = LocalAoi.current
    val genres = r.summary.topGenres.filter { it.key != "—" }.take(5)
    val total = genres.sumOf { it.ms }.coerceAtLeast(1L)
    Column(Modifier.fillMaxWidth(0.8f)) {
        val p0 = appear()
        Box(Modifier.rise(p0)) { Overline("Tus géneros") }
        Spacer(Modifier.height(AoiSpace.s2))
        Text(
            "${genres.first().key} marcó el ritmo de tu ${r.what()}", style = AoiText.titleLg.copy(fontSize = 34.sp, lineHeight = 40.sp),
            modifier = Modifier.rise(p0),
        )
        Spacer(Modifier.height(AoiSpace.s5))
        genres.forEachIndexed { i, g ->
            val p = appear(200 + i * 140)
            val f = g.ms.toFloat() / total
            Row(Modifier.fillMaxWidth().rise(p).padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(g.key, style = AoiText.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(180.dp))
                Box(Modifier.weight(1f).height(22.dp).clip(RoundedCornerShape(AoiRadius.xs)).background(c.text.copy(alpha = 0.06f))) {
                    Box(Modifier.fillMaxWidth(f * p).fillMaxHeight().background(Brush.horizontalGradient(listOf(c.aoiInk.copy(alpha = 1f - i * 0.12f), c.secondary))))
                }
                Text("${(f * 100).toInt()}%", style = AoiText.heading.copy(fontFeatureSettings = "tnum"), modifier = Modifier.width(64.dp).padding(start = 10.dp))
            }
        }
        Spacer(Modifier.height(AoiSpace.s3))
        Text("Porcentaje del tiempo entre tus 5 géneros principales.", style = AoiText.meta)
    }
}

private val MONTH_NAMES = listOf("Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre")

@Composable
private fun RhythmSlide(r: Recap) {
    val c = LocalAoi.current
    val p0 = appear()
    val grow = appear(250, 1100)
    val unit = if (r.period.month == null) "mes" else "día"
    val best = r.buckets.getOrNull(r.bestBucket)
    Column(Modifier.fillMaxWidth(0.9f)) {
        Box(Modifier.rise(p0)) { Overline("Tu ritmo") }
        Spacer(Modifier.height(AoiSpace.s2))
        if (best != null && best.second > 0) {
            Text(
                if (r.period.month == null) "${MONTH_NAMES[r.bestBucket]} fue tu mes más musical"
                else "El día ${best.first} fue tu día más musical",
                style = AoiText.titleLg.copy(fontSize = 34.sp, lineHeight = 40.sp), modifier = Modifier.rise(p0),
            )
            Text("${formatListen(best.second)} de música ese $unit.", style = AoiText.body, modifier = Modifier.rise(p0))
        }
        Spacer(Modifier.height(AoiSpace.s5))
        BucketChart(r.buckets, r.bestBucket, grow, Modifier.fillMaxWidth().height(200.dp))
        Spacer(Modifier.height(AoiSpace.s3))
        val s = r.summary
        Text(
            "Escuchaste música ${s.activeDays} de ${s.days} días. Tu mejor racha de siempre llega a ${s.bestStreak} días seguidos.",
            style = AoiText.meta.copy(color = c.text2),
        )
    }
}

@Composable
private fun BucketChart(buckets: List<Pair<String, Long>>, best: Int, grow: Float, modifier: Modifier) {
    val c = LocalAoi.current
    val max = (buckets.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(1L)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            val n = buckets.size.coerceAtLeast(1)
            val slot = size.width / n
            val bw = (slot * 0.64f).coerceAtMost(46f)
            buckets.forEachIndexed { i, (_, v) ->
                val h = (v.toFloat() / max) * (size.height - 4f) * grow
                val x = i * slot + (slot - bw) / 2
                if (v > 0) drawRoundRect(
                    if (i == best) Brush.verticalGradient(listOf(c.aoiInk, c.aoiInk)) else Brush.verticalGradient(listOf(c.secondary, c.aoi)),
                    Offset(x, size.height - h), Size(bw, h), CornerRadius(bw / 3f),
                ) else drawRoundRect(c.text.copy(alpha = 0.08f), Offset(x, size.height - 4f), Size(bw, 4f), CornerRadius(2f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            val step = if (buckets.size > 14) 5 else 1
            buckets.forEachIndexed { i, (l, _) ->
                Text(
                    if (i % step == 0 || i == buckets.lastIndex || i == best) l else "",
                    fontSize = 11.sp, color = if (i == best) c.aoiInk else c.text3, fontWeight = if (i == best) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f), maxLines = 1, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun DiscoverySlide(r: Recap) {
    val ctl = LocalController.current
    val s = r.summary
    val p0 = appear()
    val p1 = appear(300)
    val p2 = appear(600)
    Column(Modifier.fillMaxWidth(0.85f), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.rise(p0)) { Overline("Descubrimientos") }
        Spacer(Modifier.height(AoiSpace.s3))
        Row(horizontalArrangement = Arrangement.spacedBy(64.dp), modifier = Modifier.rise(p1)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Big(formatCount((s.newTracks * p1).toLong()), 72)
                Text("canciones nuevas para ti", style = AoiText.body)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Big(formatCount((s.newArtists * p1).toLong()), 72)
                Text("artistas descubiertos", style = AoiText.body)
            }
        }
        Spacer(Modifier.height(AoiSpace.s4))
        Column(Modifier.rise(p2), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "El ${(s.discoveryRate * 100).toInt()}% de lo que escuchaste era nuevo: " +
                    if (s.discoveryRate >= 0.5f) "un ${r.what()} de exploración." else "un ${r.what()} de reencuentros con tus favoritas.",
                style = AoiText.title, textAlign = TextAlign.Center,
            )
            s.firstTrack?.let { f ->
                Spacer(Modifier.height(AoiSpace.s2))
                Text("Abriste el ${r.what()} con «${f.key}»${if (f.sub.isNotBlank()) " de ${f.sub}" else ""}.", style = AoiText.meta, textAlign = TextAlign.Center)
            }
            if (r.risers.isNotEmpty()) {
                Spacer(Modifier.height(AoiSpace.s4))
                Text("En ascenso respecto a ${r.whatPrev()}", style = AoiText.label)
                Spacer(Modifier.height(AoiSpace.s2))
                Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                    r.risers.forEach { t -> RiserChip(t, t.trackId?.let { ctl.trackById[it]?.artPath }) }
                }
            }
        }
    }
}

@Composable
private fun RiserChip(t: Ranked, art: String?) {
    val c = LocalAoi.current
    val shape = RoundedCornerShape(AoiRadius.md)
    Row(
        Modifier.width(220.dp).clip(shape).background(c.surfaceRaised.copy(alpha = 0.7f)).border(1.dp, c.line, shape).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(art, t.key, Modifier.size(40.dp), RoundedCornerShape(AoiRadius.xs), sizePx = 96, iconSize = 14.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(t.key, style = AoiText.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${t.plays} reproducciones", style = AoiText.caption)
        }
    }
}

@Composable
private fun PersonalitySlide(r: Recap) {
    val (kind, text) = StatsEngine.personality(r.summary)
    val p0 = appear()
    val p1 = appear(300)
    val bar = appear(500, 900)
    Column(Modifier.fillMaxWidth(0.85f)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.rise(p0)) {
            IconTile(personalityIcon(kind), size = 72.dp)
            Spacer(Modifier.width(AoiSpace.s4))
            Column {
                Overline("Tu personalidad musical")
                Text(text.cleanCopy(), style = AoiText.titleLg.copy(fontSize = 30.sp, lineHeight = 36.sp))
            }
        }
        Spacer(Modifier.height(AoiSpace.s4))
        DaypartBar(r.summary.dayparts, bar)
        Spacer(Modifier.height(AoiSpace.s4))
        Row(Modifier.rise(p1), horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
            r.insights.filter { it.icon in setOf("session", "skip", "movie", "time") }.take(2).forEach { InsightCard(it, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun OutroSlide(r: Recap) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val s = r.summary
    val p0 = appear()
    val p1 = appear(250)
    val shape = RoundedCornerShape(AoiRadius.lg)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.width(560.dp).graphicsLayer { scaleX = 0.94f + 0.06f * p0; scaleY = 0.94f + 0.06f * p0; alpha = p0 }
                .clip(shape).background(Brush.linearGradient(listOf(c.surfaceRaised.copy(alpha = 0.92f), c.aoi.copy(alpha = 0.35f))))
                .border(1.dp, c.aoiInk.copy(alpha = 0.4f), shape).padding(28.dp),
        ) {
            Overline("AoiMelody · ${r.period.label}")
            Spacer(Modifier.height(AoiSpace.s2))
            Text("Tu ${r.what()} en música", style = AoiText.titleLg)
            Spacer(Modifier.height(AoiSpace.s4))
            Row {
                OutroCell("Minutos", formatCount(s.totalMs / 60_000), Modifier.weight(1f))
                OutroCell("Canciones", formatCount(s.uniqueTracks.toLong()), Modifier.weight(1f))
                OutroCell("Artistas", formatCount(s.uniqueArtists.toLong()), Modifier.weight(1f))
            }
            Spacer(Modifier.height(AoiSpace.s3))
            Row {
                OutroCell("Artista nº 1", s.topArtists.firstOrNull()?.key ?: "—", Modifier.weight(1f))
                OutroCell("Canción nº 1", s.topTracks.firstOrNull()?.key ?: "—", Modifier.weight(1f))
            }
            Spacer(Modifier.height(AoiSpace.s3))
            Row {
                OutroCell("Género", s.topGenres.firstOrNull { it.key != "—" }?.key ?: "—", Modifier.weight(1f))
                OutroCell("Días con música", "${s.activeDays}", Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(AoiSpace.s5))
        Row(Modifier.rise(p1), horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
            GhostButton("Ver estadísticas", { ctl.ui.go(Screen.Stats) }, icon = Icons.Rounded.BarChart)
            val prev = r.period.previous
            val hasPrev = remember(ctl.events, prev) { ctl.events.any { localDate(it.at) in prev.from..prev.to } }
            if (hasPrev) GradientButton("Rebobinar ${prev.label}", { ctl.ui.go(Screen.Recap(prev.year, prev.month)) }, icon = Icons.AutoMirrored.Rounded.ArrowForward)
        }
    }
}

@Composable
private fun OutroCell(label: String, value: String, modifier: Modifier) {
    Column(modifier.padding(end = 12.dp)) {
        Text(label, style = AoiText.caption)
        Text(value, style = AoiText.heading, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
