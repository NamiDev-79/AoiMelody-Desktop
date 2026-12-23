package com.aoimelody.ui

import com.aoimelody.ui.screens.hourAt
import com.aoimelody.ui.screens.rhythm
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RedesignTest {
    private fun days(from: LocalDate, n: Int) = List(n) { from.plus(DatePeriod(days = it)) to 60_000L }

    @Test fun `las barras se agrupan para que nunca sean demasiadas y no se pierde tiempo`() {
        for (n in listOf(1, 7, 30, 365, 700, 4000)) {
            val d = days(LocalDate(2015, 1, 1), n)
            val bars = rhythm(d)
            assertTrue(bars.size in 1..31, "$n días dan ${bars.size} barras")
            assertEquals(d.sumOf { it.second }, bars.sumOf { it.second })
        }
        assertEquals("1 ene", rhythm(days(LocalDate(2026, 1, 1), 7)).first().first)
    }

    @Test fun `el reloj señala la hora correcta`() {
        assertEquals(0, hourAt(1f, -100f))
        assertEquals(23, hourAt(-1f, -100f))
        assertEquals(6, hourAt(100f, 1f))
        assertEquals(12, hourAt(-1f, 100f))
        assertEquals(18, hourAt(-100f, -1f))
    }
}
