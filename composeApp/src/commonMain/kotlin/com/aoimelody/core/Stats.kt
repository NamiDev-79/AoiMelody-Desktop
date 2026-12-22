package com.aoimelody.core

import com.aoimelody.model.PlayEvent
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

data class Ranked(val key: String, val sub: String, val plays: Int, val ms: Long, val trackId: String? = null)

class StatsSummary(
    val totalMs: Long,
    val plays: Int,
    val uniqueTracks: Int,
    val uniqueArtists: Int,
    val uniqueAlbums: Int,
    val topTracks: List<Ranked>,
    val topArtists: List<Ranked>,
    val topAlbums: List<Ranked>,
    val topGenres: List<Ranked>,
    val byHour: LongArray,
    val heat: Array<LongArray>,
    val daily: List<Pair<LocalDate, Long>>,
    val completionRate: Float,
    val activeDays: Int,
    val avgDailyMs: Long,
    val peakHour: Int,
    val favoriteWeekday: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    /** Ventana analizada (inclusive). */
    val from: LocalDate = today(),
    val to: LocalDate = today(),
    /** Canciones escuchadas por primera vez dentro del periodo. */
    val newTracks: Int = 0,
    /** Artistas escuchados por primera vez dentro del periodo. */
    val newArtists: Int = 0,
    /** Sesiones: escuchas separadas por menos de 20 minutos de silencio. */
    val sessions: Int = 0,
    val avgSessionMs: Long = 0,
    val longestSessionMs: Long = 0,
    val byWeekday: LongArray = LongArray(7),
    /** Madrugada (0–5), mañana (6–11), tarde (12–17), noche (18–23). */
    val dayparts: LongArray = LongArray(4),
    val bestDay: Pair<LocalDate, Long>? = null,
    /** Primera canción del periodo (la que lo «abrió»). */
    val firstTrack: Ranked? = null,
) {
    val skipRate: Float get() = 1f - completionRate
    /** Parte del tiempo que se lleva el artista nº 1 (0..1). */
    val topArtistShare: Float get() = if (totalMs <= 0) 0f else (topArtists.firstOrNull()?.ms ?: 0L).toFloat() / totalMs
    /** Proporción de canciones nuevas frente a las distintas escuchadas (0..1). */
    val discoveryRate: Float get() = if (uniqueTracks == 0) 0f else newTracks.toFloat() / uniqueTracks
    val days: Int get() = (to.toEpochDays() - from.toEpochDays()).toInt() + 1
}

/** Una tarjeta de «dato curioso»: [icon] es una clave que la interfaz traduce a icono. */
data class Insight(val icon: String, val title: String, val body: String)

/** Variación de un valor frente al periodo anterior (null si no hay base para comparar). */
fun delta(now: Long, before: Long): Float? = if (before <= 0L) null else (now - before).toFloat() / before

object StatsEngine {

    fun dailyTotals(events: List<PlayEvent>): Map<LocalDate, Long> {
        val m = HashMap<LocalDate, Long>()
        for (e in events) {
            val d = localDate(e.at)
            m[d] = (m[d] ?: 0L) + e.listenedMs
        }
        return m
    }

    /** Racha actual y mejor racha de días con al menos 1 minuto de escucha. */
    fun streaks(events: List<PlayEvent>): Pair<Int, Int> {
        val days = dailyTotals(events).filterValues { it >= 60_000 }.keys
        if (days.isEmpty()) return 0 to 0
        val sorted = days.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            run = if (sorted[i - 1].plus(DatePeriod(days = 1)) == sorted[i]) run + 1 else 1
            if (run > best) best = run
        }
        val t = today()
        var cur = 0
        var d = if (t in days) t else t.minus(DatePeriod(days = 1))
        while (d in days) {
            cur++
            d = d.minus(DatePeriod(days = 1))
        }
        return cur to best
    }

    fun compute(all: List<PlayEvent>, periodDays: Int?): StatsSummary {
        val t = today()
        val from = if (periodDays == null) (all.minOfOrNull { localDate(it.at) } ?: t) else t.minus(DatePeriod(days = periodDays - 1))
        return computeRange(all, from, t, chartDays = periodDays ?: 30)
    }

    /** Periodo inmediatamente anterior de la misma duración (para comparar). */
    fun previous(all: List<PlayEvent>, s: StatsSummary): StatsSummary? {
        val len = s.days
        val to = s.from.minus(DatePeriod(days = 1))
        val from = to.minus(DatePeriod(days = len - 1))
        if (all.none { localDate(it.at) in from..to }) return null
        return computeRange(all, from, to, chartDays = len.coerceAtMost(31))
    }

    /**
     * Resumen de [from]..[to] (inclusive). [chartDays] = cuántos días mostrar en la gráfica diaria
     * (los últimos del rango); null = todos los días del rango.
     */
    fun computeRange(all: List<PlayEvent>, from: LocalDate, to: LocalDate, chartDays: Int? = null): StatsSummary {
        val t = to
        val events = all.filter { localDate(it.at) in from..to }.sortedBy { it.at }
        val totalMs = events.sumOf { it.listenedMs }
        val tracks = HashMap<String, Ranked>()
        val artists = HashMap<String, Ranked>()
        val albums = HashMap<String, Ranked>()
        val genres = HashMap<String, Ranked>()
        val byHour = LongArray(24)
        val heat = Array(7) { LongArray(24) }
        var completed = 0
        for (e in events) {
            fun bump(map: HashMap<String, Ranked>, key: String, sub: String, id: String? = null) {
                val k = key.ifBlank { "—" }
                val r = map[k]
                map[k] = if (r == null) Ranked(k, sub, 1, e.listenedMs, id) else r.copy(plays = r.plays + 1, ms = r.ms + e.listenedMs)
            }
            val tr = tracks[e.trackId]
            tracks[e.trackId] = if (tr == null) Ranked(e.title.ifBlank { e.trackId.substringAfterLast('\\').substringAfterLast('/') }, e.artist, 1, e.listenedMs, e.trackId)
            else tr.copy(plays = tr.plays + 1, ms = tr.ms + e.listenedMs)
            bump(artists, e.artist, "")
            bump(albums, e.album, e.artist)
            bump(genres, e.genre, "")
            val ldt = localDateTime(e.at)
            byHour[ldt.hour] += e.listenedMs
            heat[ldt.dayOfWeek.ordinal][ldt.hour] += e.listenedMs
            if (e.completed) completed++
        }
        val rangeDays = (to.toEpochDays() - from.toEpochDays()).toInt() + 1
        val daysWindow = (chartDays ?: rangeDays).coerceIn(1, rangeDays)
        val totals = dailyTotals(events)
        val daily = (daysWindow - 1 downTo 0).map { back ->
            val d = t.minus(DatePeriod(days = back))
            d to (totals[d] ?: 0L)
        }
        val activeDays = totals.count { it.value > 0 }
        val weekdayTotals = LongArray(7)
        for (r in 0 until 7) weekdayTotals[r] = heat[r].sum()
        val (cur, best) = streaks(all)
        val sessions = sessionLengths(events)
        return StatsSummary(
            totalMs = totalMs,
            plays = events.size,
            uniqueTracks = tracks.size,
            uniqueArtists = artists.size,
            uniqueAlbums = albums.size,
            topTracks = tracks.values.sortedWith(compareByDescending<Ranked> { it.plays }.thenByDescending { it.ms }).take(10),
            topArtists = artists.values.sortedByDescending { it.ms }.take(10),
            topAlbums = albums.values.sortedByDescending { it.ms }.take(8),
            topGenres = genres.values.sortedByDescending { it.ms }.take(8),
            byHour = byHour,
            heat = heat,
            daily = daily,
            completionRate = if (events.isEmpty()) 0f else completed.toFloat() / events.size,
            activeDays = activeDays,
            avgDailyMs = if (activeDays == 0) 0 else totalMs / activeDays,
            peakHour = byHour.indices.maxByOrNull { byHour[it] } ?: 0,
            favoriteWeekday = weekdayTotals.indices.maxByOrNull { weekdayTotals[it] } ?: 0,
            currentStreak = cur,
            bestStreak = best,
            from = from,
            to = to,
            newTracks = firstSeen(all, from) { it.trackId }.count { it.value in from..to },
            newArtists = firstSeen(all.filter { it.artist.isNotBlank() }, from) { it.artist.lowercase() }.count { it.value in from..to },
            sessions = sessions.size,
            avgSessionMs = if (sessions.isEmpty()) 0 else sessions.sum() / sessions.size,
            longestSessionMs = sessions.maxOrNull() ?: 0L,
            byWeekday = weekdayTotals,
            dayparts = LongArray(4) { p -> (p * 6 until p * 6 + 6).sumOf { byHour[it] } },
            bestDay = totals.maxByOrNull { it.value }?.toPair(),
            firstTrack = events.firstOrNull()?.let { e -> tracks[e.trackId] },
        )
    }

    /** Fecha de la primera escucha de cada clave (solo interesa si cae en o después de [from]). */
    private inline fun firstSeen(all: List<PlayEvent>, @Suppress("UNUSED_PARAMETER") from: LocalDate, key: (PlayEvent) -> String): Map<String, LocalDate> {
        val m = HashMap<String, Long>()
        for (e in all) {
            val k = key(e)
            val prev = m[k]
            if (prev == null || e.at < prev) m[k] = e.at
        }
        return m.mapValues { localDate(it.value) }
    }

    /** Duraciones de las sesiones de escucha (huecos de más de 20 min las separan). */
    fun sessionLengths(sortedEvents: List<PlayEvent>): List<Long> {
        val out = ArrayList<Long>()
        var cur = 0L
        var lastEnd = Long.MIN_VALUE
        for (e in sortedEvents) {
            val start = e.at - e.listenedMs
            if (lastEnd != Long.MIN_VALUE && start - lastEnd > 20 * 60_000L) { out += cur; cur = 0L }
            cur += e.listenedMs
            lastEnd = maxOf(lastEnd, e.at)
        }
        if (cur > 0) out += cur
        return out
    }

    /** Datos curiosos y explicaciones en lenguaje llano para el periodo. */
    fun insights(s: StatsSummary, prev: StatsSummary?): List<Insight> {
        if (s.plays == 0) return emptyList()
        val out = ArrayList<Insight>()
        val min = s.totalMs / 60_000
        // Equivalencias: hacen tangible una cifra abstracta.
        when {
            min >= 2 * 24 * 60 -> out += Insight("time", "Más de ${min / (24 * 60)} días seguidos", "Si juntaras todo lo que escuchaste sin pausas, la música sonaría ${min / (24 * 60)} días enteros.")
            min >= 120 -> out += Insight("movie", "Unas ${min / 120} películas", "Tus ${formatCount(min)} minutos equivalen a ver ${min / 120} películas de dos horas.")
            min > 0 -> out += Insight("time", "$min minutos de música", "Es como ${(min / 3.5).toInt().coerceAtLeast(1)} canciones pop de 3 minutos y medio.")
        }
        s.topArtists.firstOrNull()?.let { a ->
            val pct = (s.topArtistShare * 100).toInt()
            out += Insight(
                "artist", "$pct% para ${a.key}",
                if (pct >= 40) "Casi la mitad de tu tiempo fue para un solo artista: eso es tener un oshi."
                else "Tu artista nº 1 se lleva el $pct% del tiempo; el resto se reparte entre ${s.uniqueArtists - 1} más.",
            )
        }
        if (s.uniqueTracks > 0) {
            val pct = (s.discoveryRate * 100).toInt()
            out += Insight(
                "discover", if (pct >= 50) "Modo exploración" else "Zona de confort",
                "El $pct% de las canciones que pusiste las escuchabas por primera vez (${s.newTracks} nuevas). " +
                    if (pct >= 50) "Te encanta descubrir." else "Vuelves a lo que ya quieres.",
            )
        }
        if (s.sessions > 0) out += Insight(
            "session", "Sesiones de ${formatListen(s.avgSessionMs)}",
            "Escuchaste en ${s.sessions} sesiones; la más larga duró ${formatListen(s.longestSessionMs)}. Una sesión acaba tras 20 minutos de silencio.",
        )
        val skip = (s.skipRate * 100).toInt()
        out += Insight(
            "skip", if (skip <= 25) "Escuchas hasta el final" else "Buscas la canción perfecta",
            "El ${100 - skip}% de las canciones sonó completa y el $skip% la cambiaste antes de terminar.",
        )
        val dp = s.dayparts.indices.maxByOrNull { s.dayparts[it] } ?: 0
        out += Insight("daypart", "Tu franja: ${DAYPARTS[dp].lowercase()}", "El ${(s.dayparts[dp] * 100 / s.totalMs.coerceAtLeast(1))}% de tu escucha ocurre de ${DAYPART_RANGES[dp]}.")
        if (prev != null && prev.totalMs > 0) {
            val d = delta(s.totalMs, prev.totalMs) ?: 0f
            val pct = (kotlin.math.abs(d) * 100).toInt()
            out += Insight(
                if (d >= 0) "up" else "down",
                if (d >= 0) "+$pct% respecto al periodo anterior" else "−$pct% respecto al periodo anterior",
                "Antes: ${formatListen(prev.totalMs)}. Ahora: ${formatListen(s.totalMs)}.",
            )
        }
        return out
    }

    fun personality(s: StatsSummary): Pair<String, String> = when {
        s.plays == 0 -> "🌱" to "Tu historia musical está por comenzar"
        s.peakHour in 0..4 -> "🦉" to "Búho nocturno: tu música brilla de madrugada"
        s.peakHour in 5..9 -> "🌅" to "Alma madrugadora: empiezas el día con ritmo"
        s.peakHour in 10..15 -> "☀️" to "Energía de mediodía: la música te acompaña en tu día"
        s.peakHour in 16..19 -> "🌇" to "Atardecer melódico: tu momento es la tarde"
        else -> "🌙" to "Noche de idols: tus mejores sesiones son nocturnas"
    }
}

val DAYPARTS = listOf("Madrugada", "Mañana", "Tarde", "Noche")
val DAYPART_RANGES = listOf("0:00 a 5:59", "6:00 a 11:59", "12:00 a 17:59", "18:00 a 23:59")
val MONTHS = listOf("enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre")
val MONTHS_SHORT = listOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")

/** Periodo cerrado de un resumen «Rebobinado»: un mes concreto o un año entero. */
data class RecapPeriod(val year: Int, val month: Int? = null) {
    val from: LocalDate get() = LocalDate(year, month ?: 1, 1)
    val to: LocalDate get() = if (month == null) LocalDate(year, 12, 31)
        else LocalDate(year, month, 1).plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1))
    val label: String get() = if (month == null) "$year" else "${MONTHS[month - 1].replaceFirstChar { it.uppercase() }} $year"
    val previous: RecapPeriod get() = if (month == null) RecapPeriod(year - 1) else if (month == 1) RecapPeriod(year - 1, 12) else RecapPeriod(year, month - 1)
}

/** Datos de un «Rebobinado»: resumen, comparativa y reparto por días o por meses. */
class Recap(
    val period: RecapPeriod,
    val summary: StatsSummary,
    val prev: StatsSummary?,
    /** Días del mes o meses del año, con su tiempo de escucha. */
    val buckets: List<Pair<String, Long>>,
    val bestBucket: Int,
    /** Canciones que más crecieron frente al periodo anterior. */
    val risers: List<Ranked>,
    val insights: List<Insight>,
)

object Recaps {
    /** Meses (más recientes primero) y años con escuchas. */
    fun available(all: List<PlayEvent>): Pair<List<RecapPeriod>, List<RecapPeriod>> {
        val months = all.map { localDate(it.at).let { d -> RecapPeriod(d.year, d.monthNumber) } }.distinct()
            .sortedWith(compareByDescending<RecapPeriod> { it.year }.thenByDescending { it.month })
        val years = months.map { RecapPeriod(it.year) }.distinct()
        return months to years
    }

    fun build(all: List<PlayEvent>, p: RecapPeriod): Recap {
        val s = StatsEngine.computeRange(all, p.from, p.to, chartDays = null)
        val pp = p.previous
        val prev = StatsEngine.computeRange(all, pp.from, pp.to, chartDays = null).takeIf { it.plays > 0 }
        val inRange = all.filter { localDate(it.at) in p.from..p.to }
        val buckets: List<Pair<String, Long>> = if (p.month == null) {
            val m = LongArray(12)
            for (e in inRange) m[localDate(e.at).monthNumber - 1] += e.listenedMs
            MONTHS_SHORT.mapIndexed { i, l -> l to m[i] }
        } else {
            s.daily.map { it.first.dayOfMonth.toString() to it.second }
        }
        val prevPlays = prev?.topTracks?.associate { (it.trackId ?: it.key) to it.plays }.orEmpty()
        val risers = if (prev == null) emptyList() else s.topTracks
            .filter { (it.trackId ?: it.key) !in prevPlays || it.plays > (prevPlays[it.trackId ?: it.key] ?: 0) * 2 }
            .take(3)
        return Recap(
            p, s, prev, buckets,
            bestBucket = buckets.indices.maxByOrNull { buckets[it].second } ?: 0,
            risers = risers,
            insights = StatsEngine.insights(s, prev),
        )
    }
}