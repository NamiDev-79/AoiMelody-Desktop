package com.aoimelody.core

import com.aoimelody.model.PlayEvent
import com.aoimelody.model.Profile
import com.aoimelody.model.TrackUser
import kotlin.random.Random

data class LevelInfo(val level: Int, val xpInLevel: Long, val xpForNext: Long) {
    val progress: Float get() = (xpInLevel.toFloat() / xpForNext).coerceIn(0f, 1f)
}

data class RankTitle(val minLevel: Int, val jp: String, val es: String, val emoji: String)

object Levels {
    fun xpForNext(level: Int): Long = 100L + 50L * (level - 1)

    fun info(xp: Long): LevelInfo {
        var level = 1
        var remaining = xp
        while (remaining >= xpForNext(level)) {
            remaining -= xpForNext(level)
            level++
        }
        return LevelInfo(level, remaining, xpForNext(level))
    }

    val titles = listOf(
        RankTitle(1, "練習生", "Trainee", "🌱"),
        RankTitle(3, "新人", "Rookie", "🎒"),
        RankTitle(5, "アイドル", "Idol", "🎤"),
        RankTitle(8, "センター", "Center", "✨"),
        RankTitle(12, "スター", "Star", "⭐"),
        RankTitle(16, "トップスター", "Top Star", "🌟"),
        RankTitle(20, "レジェンド", "Legend", "👑"),
        RankTitle(30, "神", "Kami-sama", "⛩️"),
    )

    fun title(level: Int): RankTitle = titles.last { level >= it.minLevel }
    fun nextTitle(level: Int): RankTitle? = titles.firstOrNull { it.minLevel > level }
}

data class Pet(val id: String, val emoji: String, val name: String, val jp: String)

object Pets {
    val all = listOf(
        Pet("neko", "🐱", "Neko", "ねこ"),
        Pet("kitsune", "🦊", "Kitsune", "きつね"),
        Pet("usagi", "🐰", "Usagi", "うさぎ"),
        Pet("panda", "🐼", "Panda", "パンダ"),
        Pet("pen", "🐧", "Pen-chan", "ペンちゃん"),
        Pet("ryu", "🐲", "Ryū", "りゅう"),
        Pet("hamu", "🐹", "Hamu", "ハム"),
        Pet("kuma", "🐻", "Kuma", "くま"),
    )

    fun byId(id: String) = all.firstOrNull { it.id == id } ?: all.first()

    /** Etapa de evolución de la mascota según nivel: (nombre, accesorio). */
    fun stage(level: Int): Pair<String, String> = when {
        level < 3 -> "Bebé" to "🍼"
        level < 6 -> "Chibi" to "🎀"
        level < 10 -> "Idol" to "🎤"
        level < 16 -> "Estrella" to "⭐"
        level < 25 -> "Superestrella" to "👑"
        else -> "Leyenda" to "🌈"
    }

    fun mood(isPlaying: Boolean, hour: Int, todayMs: Long): Pair<String, String> = when {
        isPlaying -> "🎶" to listOf("Me encanta esta canción.", "ノリノリ", "Sube el volumen.", "Esto es puro J-pop.").random()
        hour in 0..5 -> "💤" to "¿Una canción para dormir?"
        todayMs >= 30 * 60_000 -> "💖" to "Hoy hemos escuchado mucho juntos."
        todayMs > 0 -> "😊" to "¿Seguimos con otra?"
        else -> "🥺" to "Te echaba de menos. Pon algo de música."
    }
}

enum class Tier(val label: String) { BRONZE("Bronce"), SILVER("Plata"), GOLD("Oro"), PLATINUM("Platino") }

/** Contexto agregado para evaluar logros. */
class AchCtx(
    val plays: Long,
    val totalMs: Long,
    val uniqueTracks: Long,
    val bestStreak: Long,
    val favorites: Long,
    val ratings: Long,
    val playlists: Long,
    val librarySize: Long,
    val nightPlays: Long,
    val morningPlays: Long,
    val maxDayMs: Long,
    val maxDayGenres: Long,
    val maxTrackPlays: Long,
    val level: Long,
    val counters: Map<String, Long>,
    /** Métricas extra para logros creativos (ver [Achievements.build]). */
    val extra: Map<String, Long> = emptyMap(),
)

fun AchCtx.x(key: String): Long = extra[key] ?: 0L

data class Achievement(
    val id: String,
    val emoji: String,
    val title: String,
    val desc: String,
    val target: Long,
    val xp: Int,
    val tier: Tier,
    val isTime: Boolean = false,
    val progress: (AchCtx) -> Long,
)

object Achievements {
    private const val H = 3_600_000L
    val all = listOf(
        Achievement("first_song", "🎵", "Primera nota", "Escucha tu primera canción", 1, 20, Tier.BRONZE) { it.plays },
        Achievement("plays_100", "💿", "Fan dedicado", "100 reproducciones", 100, 100, Tier.SILVER) { it.plays },
        Achievement("plays_500", "📀", "Coleccionista de momentos", "500 reproducciones", 500, 250, Tier.GOLD) { it.plays },
        Achievement("plays_2000", "🏆", "Leyenda del Oricon", "2000 reproducciones", 2000, 600, Tier.PLATINUM) { it.plays },
        Achievement("hours_1", "⏱️", "Primera hora", "Escucha 1 hora en total", H, 30, Tier.BRONZE, true) { it.totalMs },
        Achievement("hours_10", "🎧", "Audiófilo", "Escucha 10 horas en total", 10 * H, 120, Tier.SILVER, true) { it.totalMs },
        Achievement("hours_50", "🌙", "Maratón de idols", "Escucha 50 horas en total", 50 * H, 300, Tier.GOLD, true) { it.totalMs },
        Achievement("hours_200", "🌌", "Universo musical", "Escucha 200 horas en total", 200 * H, 800, Tier.PLATINUM, true) { it.totalMs },
        Achievement("explorer_50", "🧭", "Alma exploradora", "Escucha 50 canciones distintas", 50, 100, Tier.SILVER) { it.uniqueTracks },
        Achievement("explorer_300", "🗺️", "Mapa del sonido", "Escucha 300 canciones distintas", 300, 300, Tier.GOLD) { it.uniqueTracks },
        Achievement("streak_3", "🔥", "Racha encendida", "Escucha música 3 días seguidos", 3, 60, Tier.BRONZE) { it.bestStreak },
        Achievement("streak_7", "⚡", "Semana perfecta", "Racha de 7 días", 7, 150, Tier.SILVER) { it.bestStreak },
        Achievement("streak_30", "🌸", "Hanami eterno", "Racha de 30 días", 30, 600, Tier.PLATINUM) { it.bestStreak },
        Achievement("night_owl", "🦉", "Búho nocturno", "10 canciones entre las 0:00 y las 4:59", 10, 80, Tier.SILVER) { it.nightPlays },
        Achievement("early_bird", "🌅", "Canción del amanecer", "10 canciones entre las 5:00 y las 7:59", 10, 80, Tier.SILVER) { it.morningPlays },
        Achievement("fav_10", "💖", "Corazón idol", "Marca 10 favoritas", 10, 60, Tier.BRONZE) { it.favorites },
        Achievement("fav_50", "💘", "Oshi-katsu", "Marca 50 favoritas", 50, 200, Tier.GOLD) { it.favorites },
        Achievement("curator", "📝", "Curador/a", "Crea 3 playlists", 3, 80, Tier.SILVER) { it.playlists },
        Achievement("library_500", "📚", "Gran biblioteca", "Ten 500 canciones en tu biblioteca", 500, 150, Tier.GOLD) { it.librarySize },
        Achievement("critic", "⭐", "Jurado del Kōhaku", "Valora 20 canciones", 20, 80, Tier.SILVER) { it.ratings },
        Achievement("eq_master", "🎚️", "Ingeniería de sonido", "Usa el ecualizador", 1, 40, Tier.BRONZE) { it.counters["eq"] ?: 0 },
        Achievement("karaoke", "🎤", "Karaoke star", "Sigue letras sincronizadas 5 veces", 5, 60, Tier.SILVER) { it.counters["lyrics"] ?: 0 },
        Achievement("marathon", "🏃", "Día de maratón", "Escucha 3 horas en un solo día", 3 * H, 150, Tier.GOLD, true) { it.maxDayMs },
        Achievement("rainbow", "🌈", "Arcoíris de géneros", "5 géneros distintos en un día", 5, 100, Tier.SILVER) { it.maxDayGenres },
        Achievement("kamioshi", "💞", "Kami-oshi", "Escucha una misma canción 25 veces", 25, 120, Tier.GOLD) { it.maxTrackPlays },
        Achievement("mini", "🪟", "Modo compacto", "Usa el mini reproductor", 1, 30, Tier.BRONZE) { it.counters["mini"] ?: 0 },
        Achievement("stylist", "🎨", "Estilista", "Cambia el tema de la app", 1, 30, Tier.BRONZE) { it.counters["theme"] ?: 0 },
        Achievement("center", "👑", "Centro del escenario", "Alcanza el nivel 10", 10, 200, Tier.PLATINUM) { it.level },
        // ── Logros creativos
        Achievement("artists_100", "🎙️", "Coleccionista de voces", "Escucha a 100 artistas distintos", 100, 250, Tier.GOLD) { it.x("artists") },
        Achievement("genres_15", "🧭", "Atlas sonoro", "Escucha 15 géneros distintos", 15, 150, Tier.SILVER) { it.x("genres") },
        Achievement("oshi_50", "💌", "Oshi absoluto", "50 reproducciones de un mismo artista", 50, 120, Tier.SILVER) { it.x("maxArtistPlays") },
        Achievement("album_day", "💿", "Ritual del álbum", "8 canciones distintas de un mismo álbum en un día", 8, 100, Tier.SILVER) { it.x("maxAlbumDay") },
        Achievement("discover_day", "🔭", "Día de descubrimientos", "10 canciones nuevas para ti en un solo día", 10, 100, Tier.SILVER) { it.x("maxNewDay") },
        Achievement("no_skip", "🎯", "Ni un salto", "20 canciones completas seguidas, sin cambiar ninguna", 20, 120, Tier.GOLD) { it.x("completeRun") },
        Achievement("session_2h", "🌊", "Sesión sin fin", "Una sesión continua de 2 horas", 2 * H, 150, Tier.GOLD, true) { it.x("longestSession") },
        Achievement("full_moon", "🌕", "Luna llena", "Escucha música 28 días de un mismo mes", 28, 400, Tier.PLATINUM) { it.x("maxMonthDays") },
        Achievement("four_seasons", "🍂", "Cuatro estaciones", "Escucha en primavera, verano, otoño e invierno", 4, 200, Tier.GOLD) { it.x("seasons") },
        Achievement("nihongo", "🗾", "Nihongo jōzu", "30 reproducciones de canciones con título en japonés", 30, 80, Tier.SILVER) { it.x("jpPlays") },
        Achievement("new_year", "🎍", "Primera canción del año", "Escucha música un 1 de enero", 1, 80, Tier.SILVER) { it.x("newYear") },
        Achievement("midnight", "🕛", "Campanada de medianoche", "Termina una canción justo entre las 0:00 y las 0:01", 1, 60, Tier.BRONZE) { it.x("midnight") },
        Achievement("weekend_3h", "🎪", "Fin de semana idol", "3 horas de música en un sábado o domingo", 3 * H, 120, Tier.SILVER, true) { it.x("weekendMaxDay") },
        Achievement("full_day", "🌗", "De sol a luna", "Escucha por la mañana, por la tarde y por la noche el mismo día", 1, 60, Tier.BRONZE) { it.x("fullDay") },
        Achievement("rewind", "📼", "Rebobinado", "Abre tu resumen mensual o anual", 1, 40, Tier.BRONZE) { it.counters["recap"] ?: 0 },
        Achievement("translator", "🈳", "Lost in translation", "Traduce letras 5 veces", 5, 60, Tier.BRONZE) { it.counters["translate"] ?: 0 },
        Achievement("pet_pal", "🐾", "Mejores amigos", "Acaricia a tu mascota 30 veces", 30, 60, Tier.BRONZE) { it.counters["pet_touch"] ?: 0 },
        Achievement("one_hit", "🔁", "Bucle eterno", "Escucha una misma canción 10 veces en un solo día", 10, 80, Tier.SILVER) { it.x("maxTrackDay") },
    )

    fun build(
        events: List<PlayEvent>,
        user: Map<String, TrackUser>,
        playlists: Int,
        librarySize: Int,
        profile: Profile,
    ): AchCtx {
        var totalMs = 0L
        var night = 0L
        var morning = 0L
        val dayMs = HashMap<String, Long>()
        val dayGenres = HashMap<String, MutableSet<String>>()
        val perTrack = HashMap<String, Long>()
        val artists = HashMap<String, Long>()
        val genres = HashSet<String>()
        val albumDay = HashMap<String, MutableSet<String>>()
        val trackDay = HashMap<String, Long>()
        val monthDays = HashMap<String, MutableSet<Int>>()
        val seasons = HashSet<Int>()
        val dayParts = HashMap<String, MutableSet<Int>>()
        val firstSeen = HashMap<String, String>()
        val newPerDay = HashMap<String, Long>()
        var jpPlays = 0L
        var newYear = 0L
        var midnight = 0L
        var run = 0L
        var bestRun = 0L
        val weekendDay = HashMap<String, Long>()
        for (e in events.sortedBy { it.at }) {
            totalMs += e.listenedMs
            val ldt = localDateTime(e.at)
            if (ldt.hour in 0..4) night++
            if (ldt.hour in 5..7) morning++
            val dk = ldt.date.toString()
            dayMs[dk] = (dayMs[dk] ?: 0L) + e.listenedMs
            if (e.genre.isNotBlank()) dayGenres.getOrPut(dk) { HashSet() }.add(e.genre.lowercase())
            perTrack[e.trackId] = (perTrack[e.trackId] ?: 0L) + 1
            if (e.artist.isNotBlank()) artists[e.artist.lowercase()] = (artists[e.artist.lowercase()] ?: 0L) + 1
            if (e.genre.isNotBlank()) genres += e.genre.lowercase()
            if (e.album.isNotBlank()) albumDay.getOrPut("$dk|${e.album.lowercase()}") { HashSet() }.add(e.trackId)
            trackDay["$dk|${e.trackId}"] = (trackDay["$dk|${e.trackId}"] ?: 0L) + 1
            monthDays.getOrPut("${ldt.year}-${ldt.monthNumber}") { HashSet() }.add(ldt.dayOfMonth)
            seasons += when (ldt.monthNumber) { 3, 4, 5 -> 0; 6, 7, 8 -> 1; 9, 10, 11 -> 2; else -> 3 }
            dayParts.getOrPut(dk) { HashSet() }.add(ldt.hour / 6)
            if (e.trackId !in firstSeen) { firstSeen[e.trackId] = dk; newPerDay[dk] = (newPerDay[dk] ?: 0L) + 1 }
            if (e.title.any { it in '\u3040'..'\u30FF' || it in '\u4E00'..'\u9FFF' }) jpPlays++
            if (ldt.monthNumber == 1 && ldt.dayOfMonth == 1) newYear = 1
            if (ldt.hour == 0 && ldt.minute == 0) midnight = 1
            if (e.completed) { run++; if (run > bestRun) bestRun = run } else run = 0
            if (ldt.dayOfWeek.ordinal >= 5) weekendDay[dk] = (weekendDay[dk] ?: 0L) + e.listenedMs
        }
        val extra = mapOf(
            "artists" to artists.size.toLong(),
            "genres" to genres.size.toLong(),
            "maxArtistPlays" to (artists.values.maxOrNull() ?: 0L),
            "maxAlbumDay" to (albumDay.values.maxOfOrNull { it.size.toLong() } ?: 0L),
            "maxNewDay" to (newPerDay.values.maxOrNull() ?: 0L),
            "completeRun" to bestRun,
            "longestSession" to (StatsEngine.sessionLengths(events.sortedBy { it.at }).maxOrNull() ?: 0L),
            "maxMonthDays" to (monthDays.values.maxOfOrNull { it.size.toLong() } ?: 0L),
            "seasons" to seasons.size.toLong(),
            "jpPlays" to jpPlays,
            "newYear" to newYear,
            "midnight" to midnight,
            "weekendMaxDay" to (weekendDay.values.maxOrNull() ?: 0L),
            "fullDay" to if (dayParts.values.any { it.containsAll(listOf(1, 2, 3)) }) 1L else 0L,
            "maxTrackDay" to (trackDay.values.maxOrNull() ?: 0L),
        )
        return AchCtx(
            plays = events.size.toLong(),
            totalMs = totalMs,
            uniqueTracks = perTrack.size.toLong(),
            bestStreak = StatsEngine.streaks(events).second.toLong(),
            favorites = user.values.count { it.favorite }.toLong(),
            ratings = user.values.count { it.rating > 0 }.toLong(),
            playlists = playlists.toLong(),
            librarySize = librarySize.toLong(),
            nightPlays = night,
            morningPlays = morning,
            maxDayMs = dayMs.values.maxOrNull() ?: 0L,
            maxDayGenres = dayGenres.values.maxOfOrNull { it.size.toLong() } ?: 0L,
            maxTrackPlays = perTrack.values.maxOrNull() ?: 0L,
            level = Levels.info(profile.xp).level.toLong(),
            counters = profile.counters,
            extra = extra,
        )
    }
}

enum class MissionKind { MINUTES, TRACKS, ARTISTS, NEW_TRACKS, FAVORITES, GENRES, COMPLETE }

data class Mission(val id: String, val emoji: String, val text: String, val target: Long, val xp: Int, val kind: MissionKind)

data class MissionProgress(val mission: Mission, val current: Long, val done: Boolean) {
    val fraction: Float get() = (current.toFloat() / mission.target).coerceIn(0f, 1f)
}

object Missions {
    private val pool = listOf(
        Mission("min20", "⏰", "Escucha 20 minutos de música", 20, 40, MissionKind.MINUTES),
        Mission("min45", "🎧", "Escucha 45 minutos de música", 45, 80, MissionKind.MINUTES),
        Mission("tracks8", "🎵", "Reproduce 8 canciones distintas", 8, 50, MissionKind.TRACKS),
        Mission("tracks15", "🎶", "Reproduce 15 canciones distintas", 15, 80, MissionKind.TRACKS),
        Mission("artists4", "🎤", "Escucha 4 artistas diferentes", 4, 50, MissionKind.ARTISTS),
        Mission("new3", "🌱", "Descubre 3 canciones que nunca habías escuchado", 3, 60, MissionKind.NEW_TRACKS),
        Mission("fav2", "💖", "Añade 2 canciones a favoritas", 2, 30, MissionKind.FAVORITES),
        Mission("genres3", "🌈", "Explora 3 géneros distintos", 3, 50, MissionKind.GENRES),
        Mission("complete5", "✅", "Escucha 5 canciones completas", 5, 40, MissionKind.COMPLETE),
    )

    fun forDate(key: String): List<Mission> {
        var seed = 7
        for (c in key) seed = seed * 31 + c.code
        val rnd = Random(seed)
        val picked = ArrayList<Mission>()
        for (m in pool.shuffled(rnd)) {
            if (picked.none { it.kind == m.kind }) picked += m
            if (picked.size == 3) break
        }
        return picked
    }

    fun progress(
        events: List<PlayEvent>,
        profile: Profile,
        liveMs: Long,
    ): List<MissionProgress> {
        val key = dateKey()
        val todayDate = today()
        val todayEvents = events.filter { localDate(it.at) == todayDate }
        val before = HashSet<String>()
        for (e in events) if (localDate(e.at) < todayDate) before += e.trackId
        val done = if (profile.missionsDate == key) profile.missionsDone.toSet() else emptySet()
        return forDate(key).map { m ->
            val cur: Long = when (m.kind) {
                MissionKind.MINUTES -> (todayEvents.sumOf { it.listenedMs } + liveMs) / 60_000
                MissionKind.TRACKS -> todayEvents.map { it.trackId }.distinct().size.toLong()
                MissionKind.ARTISTS -> todayEvents.map { it.artist.lowercase() }.filter { it.isNotBlank() }.distinct().size.toLong()
                MissionKind.NEW_TRACKS -> todayEvents.map { it.trackId }.distinct().count { it !in before }.toLong()
                MissionKind.FAVORITES -> profile.counters["fav:$key"] ?: 0L
                MissionKind.GENRES -> todayEvents.map { it.genre.lowercase() }.filter { it.isNotBlank() }.distinct().size.toLong()
                MissionKind.COMPLETE -> todayEvents.count { it.completed }.toLong()
            }
            MissionProgress(m, cur.coerceAtMost(m.target), m.id in done || cur >= m.target)
        }
    }
}

object EqPresets {
    val bands = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
    val freqs = floatArrayOf(31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)
    val presets: List<Pair<String, List<Float>>> = listOf(
        "Plano" to listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        "J-Pop ✨" to listOf(3f, 2f, 0f, -1f, 0f, 1f, 3f, 4f, 3f, 2f),
        "Anime OST" to listOf(4f, 3f, 1f, 0f, -1f, 0f, 2f, 3f, 4f, 4f),
        "City Pop" to listOf(2f, 3f, 2f, 0f, -1f, 0f, 1f, 2f, 3f, 3f),
        "Vocal Idol" to listOf(-2f, -1f, 0f, 2f, 4f, 4f, 3f, 1f, 0f, -1f),
        "Bass Boost" to listOf(7f, 6f, 4f, 2f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Rock" to listOf(5f, 4f, 2f, -1f, -2f, -1f, 2f, 4f, 5f, 5f),
        "Electrónica" to listOf(6f, 5f, 1f, 0f, -2f, 1f, 0f, 2f, 5f, 6f),
        "Lo-fi Night" to listOf(3f, 2f, 1f, 0f, -1f, -2f, -2f, -3f, -4f, -5f),
        "Agudos" to listOf(0f, 0f, 0f, 0f, 0f, 1f, 3f, 5f, 6f, 7f),
    )
}
