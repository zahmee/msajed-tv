package com.msajed.tv.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class RemindersTest {
    private val hijri = HijriCalendar()
    private val cfg = MosqueConfig(fastingReminders = true, eidPrayerMinutes = 15)

    private fun day(year: Int, month: Int, day: Int): LocalDate = hijri.monthStart(HijriMonth(year, month))!!.plusDays(day - 1L)
    private fun at(date: LocalDate, hour: Int, minute: Int = 0, c: MosqueConfig = cfg) =
        Reminders.at(date.atTime(hour, minute).atZone(c.zoneId), PrayerCalculator.compute(date, c), c)
    private fun eid(date: LocalDate, hour: Int, c: MosqueConfig = cfg) = at(date, hour, c = c).filterIsInstance<Reminder.EidPrayer>().singleOrNull()

    @Test fun nothingUnlessTurnedOn() {
        val off = MosqueConfig()
        val start = LocalDate.of(2027, 1, 1)
        assertTrue((0L..400L).all { at(start.plusDays(it), 20, c = off).isEmpty() })
    }

    @Test fun fastingIsNeverRecommendedOnAForbiddenDayOrInRamadan() {
        for (year in 1448..1460) {
            for (d in 1..4) assertNull(Reminders.fastingOn(day(year, 12, 9 + d), hijri)) // Adha and Tashreeq
            assertNull(Reminders.fastingOn(day(year, 10, 1), hijri))
            for (d in 1..29) assertNull(Reminders.fastingOn(day(year, 9, d), hijri))
            for (d in 1..2) assertNull(Reminders.fastingOn(day(year, 9, 1).minusDays(d.toLong()), hijri))
        }
    }

    @Test fun seasonsComeBeforeTheWeekday() {
        for (year in 1448..1460) {
            assertEquals(FastingDay.ARAFAH, Reminders.fastingOn(day(year, 12, 9), hijri))
            assertEquals(FastingDay.TASUA, Reminders.fastingOn(day(year, 1, 9), hijri))
            assertEquals(FastingDay.ASHURA, Reminders.fastingOn(day(year, 1, 10), hijri))
            assertEquals(FastingDay.SIX_OF_SHAWWAL, Reminders.fastingOn(day(year, 10, 2), hijri))
            assertEquals(FastingDay.WHITE_DAYS, Reminders.fastingOn(day(year, 7, 13), hijri))
        }
    }

    @Test fun mondayAndThursdayFromAsrOfTheDayBefore() {
        val sunday = LocalDate.of(2026, 11, 1)
        assertEquals(DayOfWeek.SUNDAY, sunday.dayOfWeek)
        assertTrue(at(sunday, 12).isEmpty())
        assertEquals(listOf(Reminder.Fasting(FastingDay.MONDAY)), at(sunday, 17))
        assertEquals(listOf(Reminder.Fasting(FastingDay.THURSDAY)), at(sunday.plusDays(3), 23, 59))
        assertTrue(at(sunday.plusDays(1), 17).isEmpty())
    }

    @Test fun eidPrayerIsMinutesAfterSunriseOfItsOwnDay() {
        for (year in 1448..1460) for ((adha, date) in listOf(false to day(year, 10, 1), true to day(year, 12, 10))) {
            val expected = PrayerCalculator.compute(date, cfg).sunrise.plusMinutes(15)
            val before = eid(date.minusDays(1), 10)!!
            assertEquals(adha, before.adha)
            assertEquals(expected, before.at)
            assertEquals(0, eid(date, 1)!!.daysLeft)
            assertNull(eid(date, 9))          // after the prayer
            assertNull(eid(date.plusDays(1), 1))
        }
    }

    /** On the 29th nobody knows yet whether tomorrow is the Eid. */
    @Test fun tomorrowIsSaidOnlyWhenItIsCertain() {
        for (year in 1448..1460) {
            assertNull(eid(day(year, 9, 28), 20))
            assertNull(eid(day(year, 9, 29), 20)!!.daysLeft)
            if (hijri.lengthOf(HijriMonth(year, 9)) == 30) assertEquals(1, eid(day(year, 9, 30), 20)!!.daysLeft)
            assertEquals(1, eid(day(year, 12, 9), 20)!!.daysLeft)
        }
    }

    @Test fun followAnAnnouncedMonthStart() {
        val moved = cfg.copy(monthCorrections = mapOf(HijriMonth(1448, 12) to 1))
        val arafah = day(1448, 12, 9)
        assertEquals(FastingDay.ARAFAH, Reminders.fastingOn(arafah.plusDays(1), moved.hijri))
        assertNull(eid(arafah, 10, moved))
        assertEquals(1, eid(arafah.plusDays(1), 10, moved)!!.daysLeft)
    }

    @Test fun duhaAndTheNightAreCountedFromTheirEnds() {
        val c = MosqueConfig(extraTimes = true)
        val date = LocalDate.of(2026, 12, 30)
        val today = PrayerCalculator.compute(date, c)
        val fajr = PrayerCalculator.compute(date.plusDays(1), c).fajr
        assertEquals(listOf(Reminder.Duha(today.sunrise.plusMinutes(15), today.dhuhr.minusMinutes(10))), at(date, 9, c = c))
        assertTrue(at(date, 6, 30, c).isEmpty())  // before sunrise
        assertTrue(at(date, 12, 20, c).isEmpty()) // the sun is overhead
        assertTrue(at(date, 15, 0, c).isEmpty())
        val night = at(date, 20, c = c).single() as Reminder.Night
        assertEquals(java.time.Duration.between(today.maghrib, night.middle), java.time.Duration.between(night.middle, fajr))
        assertEquals(java.time.Duration.between(today.maghrib, night.lastThird).seconds, 2 * java.time.Duration.between(night.lastThird, fajr).seconds)
        assertEquals(listOf(night), at(date.plusDays(1), 2, c = c)) // the same night after midnight
    }

    @Test fun eidDaysOfBothFeasts() {
        for (year in 1448..1452) {
            assertTrue(Reminders.isEid(day(year, 10, 1), hijri) && Reminders.isEid(day(year, 12, 10), hijri))
            assertFalse(Reminders.isEid(day(year, 10, 2), hijri) || Reminders.isEid(day(year, 12, 9), hijri) || Reminders.isEid(day(year, 9, 29), hijri))
        }
    }
}
