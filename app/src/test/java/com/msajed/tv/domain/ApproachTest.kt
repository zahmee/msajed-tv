package com.msajed.tv.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ApproachTest {
    private val cfg = MosqueConfig()
    private val today = PrayerCalculator.compute(LocalDate.of(2026, 12, 30), cfg)
    private val tomorrow = PrayerCalculator.compute(LocalDate.of(2026, 12, 31), cfg)

    @Test fun theBarFillsFromOneAdhanToTheNext() {
        fun at(minutesAfterAsr: Long) = Approach.at(today.asr.plusMinutes(minutesAfterAsr), today, Prayer.MAGHRIB, today.maghrib)
        assertEquals(0f, at(0).passed, .001f)
        val whole = java.time.Duration.between(today.asr, today.maghrib).toMinutes()
        assertEquals(.5f, at(whole / 2).passed, .01f)
        assertEquals(1f, at(whole).passed, .001f)
    }

    @Test fun theColourFollowsTheMinutesLeftWhicheverThePrayer() {
        for (p in listOf(Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)) {
            val adhan = today.adhanOf(p)
            fun heat(left: Long) = Approach.at(adhan.minusMinutes(left), today, p, adhan).heat
            assertEquals(0f, heat(61), 0f)
            assertEquals(.5f, heat(35), .001f)
            assertEquals(1f, heat(10), 0f)
            assertEquals(1f, heat(1), 0f)
        }
    }

    @Test fun theNightIsOneBarBeforeAndAfterMidnight() {
        val evening = Approach.at(today.date.atTime(23, 59).atZone(cfg.zoneId), today, Prayer.FAJR, tomorrow.fajr)
        val morning = Approach.at(tomorrow.date.atTime(0, 1).atZone(cfg.zoneId), tomorrow, Prayer.FAJR, tomorrow.fajr)
        assertTrue(evening.passed in .4f.. .5f)
        assertEquals(evening.passed, morning.passed, .01f)
        assertTrue(morning.passed > evening.passed)
    }
}
