package com.msajed.tv.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class NextEventTest {
    private val cfg = MosqueConfig(iqamaFixed = mapOf(Prayer.ASR to LocalTime.of(16, 0)))
    private val thursday = PrayerCalculator.compute(LocalDate.of(2026, 12, 31), cfg)
    private val friday = PrayerCalculator.compute(LocalDate.of(2027, 1, 1), cfg)

    private fun at(day: DayTimes, now: java.time.ZonedDateTime) =
        NextEvent.at(now, day, PrayerCalculator.compute(day.date.plusDays(1), cfg).fajr, cfg)

    @Test fun beforeFajrItIsTodaysFajr() =
        assertEquals(NextEvent.Adhan(Prayer.FAJR, thursday.fajr), at(thursday, thursday.date.atStartOfDay(cfg.zoneId)))

    @Test fun fromTheAdhanItIsTheIqama() {
        val start = at(thursday, thursday.maghrib) as NextEvent.Iqama
        assertEquals(thursday.maghrib.plusMinutes(10), start.at)
        assertEquals(0f, start.passed, 0f)
        assertEquals(.5f, (at(thursday, thursday.maghrib.plusMinutes(5)) as NextEvent.Iqama).passed, .01f)
    }

    @Test fun fromTheIqamaItIsTheNextAdhan() =
        assertEquals(NextEvent.Adhan(Prayer.ISHA, thursday.isha), at(thursday, thursday.maghrib.plusMinutes(10)))

    @Test fun aFixedIqamaIsFollowed() =
        assertEquals(LocalTime.of(16, 0), (at(thursday, thursday.asr.plusMinutes(1))).at.toLocalTime())

    @Test fun onFridayTheKhutbahIsWaitedFor() {
        val event = at(friday, friday.dhuhr.plusMinutes(1))
        assertTrue(event is NextEvent.Iqama)
        assertEquals(friday.dhuhr.plusMinutes(30), event.at)
    }

    @Test fun afterIshaItIsTomorrowsFajr() =
        assertEquals(NextEvent.Adhan(Prayer.FAJR, friday.fajr), at(thursday, thursday.isha.plusHours(1)))
}
