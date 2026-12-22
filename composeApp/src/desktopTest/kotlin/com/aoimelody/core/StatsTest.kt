package com.aoimelody.core

import com.aoimelody.model.PlayEvent
import com.aoimelody.model.Profile
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class StatsTest {
    private val zone = TimeZone.currentSystemDefault()
    private val min = 60_000L

    /** Evento que termina en la fecha/hora indicada (hora local). */
    private fun ev(
        y: Int, mo: Int, d: Int, h: Int, mi: Int = 0, id: String = "t1", ms: Long = 3 * min,
        artist: String = "A", album: String = "Al", genre: String = "Pop", title: String = "Song", completed: Boolean = true,
    ) = PlayEvent(id, LocalDateTime(y, mo, d, h, mi).toInstant(zone).toEpochMilliseconds(), ms, completed, artist, album, genre, title)

    @Test
    fun recapPeriodBoundaries() {
        assertEquals(LocalDate(2024, 2, 29), RecapPeriod(2024, 2).to)
        assertEquals(LocalDate(2025, 12, 31), RecapPeriod(2025).to)
        assertEquals(RecapPeriod(2024, 12), RecapPeriod(2025, 1).previous)
        assertEquals(RecapPeriod(2024), RecapPeriod(2025).previous)
    }

    @Test
    fun monthlyRecapCountsOnlyItsMonthAndComparesWithPrevious() {
        val events = listOf(
            ev(2025, 9, 30, 20, id = "old"),
            ev(2025, 10, 1, 9, id = "a"),
            ev(2025, 10, 1, 9, 5, id = "a"),
            ev(2025, 10, 15, 22, id = "b", artist = "B"),
            ev(2025, 11, 1, 10, id = "c"),
        )
        val r = Recaps.build(events, RecapPeriod(2025, 10))
        assertEquals(3, r.summary.plays)
        assertEquals(31, r.buckets.size)
        assertEquals("a", r.summary.topTracks.first().trackId)
        assertEquals(2, r.summary.newTracks) // a y b eran nuevas; "old" no cuenta
        assertEquals(1, r.summary.newArtists) // B
        assertNotNull(r.prev)
        assertEquals(0, r.bestBucket) // día 1
    }

    @Test
    fun yearlyRecapHasTwelveMonthBuckets() {
        val events = listOf(ev(2025, 3, 2, 12), ev(2025, 3, 9, 12), ev(2025, 7, 1, 12))
        val r = Recaps.build(events, RecapPeriod(2025))
        assertEquals(12, r.buckets.size)
        assertEquals(2, r.bestBucket) // marzo
        assertNull(r.prev)
    }

    @Test
    fun sessionsSplitAfterTwentyMinutesOfSilence() {
        val sorted = listOf(
            ev(2025, 5, 1, 10, 0), ev(2025, 5, 1, 10, 3), ev(2025, 5, 1, 10, 6), // sesión de 9 min
            ev(2025, 5, 1, 12, 0), // otra sesión
        ).sortedBy { it.at }
        assertEquals(listOf(9 * min, 3 * min), StatsEngine.sessionLengths(sorted))
    }

    @Test
    fun creativeAchievementMetrics() {
        val events = buildList {
            repeat(10) { add(ev(2025, 1, 1, 8, it, id = "loop", title = "夜に駆ける")) } // mañana, 1 de enero
            add(ev(2025, 1, 1, 14, id = "x", completed = false)) // tarde, salto
            add(ev(2025, 1, 1, 21, id = "y")) // noche
            add(ev(2025, 1, 2, 0, 0, id = "z")) // medianoche
        }
        val ctx = Achievements.build(events, emptyMap(), 0, 0, Profile())
        assertEquals(10L, ctx.x("maxTrackDay"))
        assertEquals(10L, ctx.x("jpPlays"))
        assertEquals(1L, ctx.x("newYear"))
        assertEquals(1L, ctx.x("midnight"))
        assertEquals(1L, ctx.x("fullDay"))
        assertEquals(10L, ctx.x("completeRun"))
        assertEquals(1L, ctx.x("seasons"))
    }
}
