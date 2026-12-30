package com.msajed.tv.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

class HijriCalendarTest {

    private val ramadan = HijriMonth(1448, 9)
    private val plain = HijriCalendar()

    private fun days(from: LocalDate, count: Long) = (0 until count).map(from::plusDays)

    @Test fun withoutCorrectionsItIsUmmAlQura() {
        for (d in days(LocalDate.of(2026, 1, 1), 5 * 365)) for (offset in -2..2) {
            val h = HijrahDate.from(d.plusDays(offset.toLong()))
            assertEquals("$d $offset", HijriDate(h.get(ChronoField.YEAR), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.DAY_OF_MONTH)),
                HijriCalendar(offset).fromGregorian(d))
        }
    }

    /** Every start that can be announced over ten years, and what it does to the days around it. */
    @Test fun announcedStartKeepsEveryMonthAt29Or30Days() {
        var accepted = 0
        for (year in 1448..1457) for (month in 1..12) for (step in listOf(-1, 1)) {
            val m = HijriMonth(year, month)
            val before = plain.lengthOf(m.previous())!!
            val corrections = plain.withMonthStart(m, step)
            // Refused only when the month before would have 28 or 31 days.
            assertEquals("$m $step", before + step in 29..30, corrections != null)
            if (corrections == null) continue
            accepted++
            val moved = HijriCalendar(corrections = corrections)
            val start = plain.monthStart(m)!!.plusDays(step.toLong())
            assertEquals(start, moved.monthStart(m))
            assertEquals(HijriDate(year, month, 1), moved.fromGregorian(start))
            assertEquals(plain.monthStart(m.previous()), moved.monthStart(m.previous()))
            // Days follow each other with no gap or repeat, and a year later nothing is left of it.
            val run = days(plain.monthStart(m.previous())!!, 400).map { moved.fromGregorian(it)!! }
            assertTrue("$m $step", run.zipWithNext().all { (a, b) ->
                if (b.yearMonth == a.yearMonth) b.day == a.day + 1 else b.day == 1 && a.day in 29..30 && b.yearMonth == a.yearMonth.next()
            })
            assertEquals(plain.fromGregorian(start.plusDays(400)), moved.fromGregorian(start.plusDays(400)))
            // Moving it back removes the months that had to follow it too.
            assertEquals(emptyMap<HijriMonth, Int>(), moved.withMonthStart(m, 0))
        }
        assertEquals(120, accepted) // exactly one direction is possible for each month
        assertEquals(null, plain.withMonthStart(ramadan, 2))
    }

    @Test fun earlierMonthsKeepTheirCorrections() {
        val first = HijriMonth(1448, 8)
        val step = listOf(-1, 1).first { plain.withMonthStart(first, it) != null }
        val once = HijriCalendar(corrections = plain.withMonthStart(first, step)!!)
        assertEquals(step, once.withMonthStart(HijriMonth(1448, 11), 0)!![first])
    }

    @Test fun keysAreReadBack() {
        assertEquals(ramadan, HijriMonth.fromKey(ramadan.key))
        for (bad in listOf("", "1448", "1448-13", "a-b")) assertEquals(null, HijriMonth.fromKey(bad))
        assertEquals("رمضان", ramadan.arabic)
        assertEquals(HijriMonth(1449, 1), HijriMonth(1448, 12).next())
        assertEquals(HijriMonth(1447, 12), HijriMonth(1448, 1).previous())
    }
}
