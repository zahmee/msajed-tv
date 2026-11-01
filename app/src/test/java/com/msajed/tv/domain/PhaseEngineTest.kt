package com.msajed.tv.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class PhaseEngineTest {

    private val zone = ZoneId.of("Asia/Riyadh")
    private val date = LocalDate.of(2026, 11, 2)
    private fun at(h: Int, m: Int) = ZonedDateTime.of(date, java.time.LocalTime.of(h, m), zone)

    private val day = DayTimes(
        date = date,
        fajr = at(5, 0), sunrise = at(6, 20), dhuhr = at(12, 0),
        asr = at(15, 10), maghrib = at(17, 40), isha = at(19, 10),
    )
    private val cfg = MosqueConfig()
    private val tomorrowFajr = at(5, 0).plusDays(1)

    private fun phase(h: Int, m: Int) = PhaseEngine.phaseAt(at(h, m), day, tomorrowFajr, cfg)

    @Test fun normalBeforeDhuhr() =
        assertEquals(ScreenPhase.Normal(Prayer.DHUHR, at(12, 0)), phase(10, 0))

    @Test fun preAdhan() = assertTrue(phase(11, 57) is ScreenPhase.PreAdhan)

    @Test fun adhan() = assertTrue(phase(12, 1) is ScreenPhase.Adhan)

    @Test fun iqamaCountdown() =
        assertEquals(ScreenPhase.IqamaCountdown(Prayer.DHUHR, at(12, 20)), phase(12, 10))

    @Test fun inPrayer() = assertTrue(phase(12, 25) is ScreenPhase.InPrayer)

    @Test fun backToNormalAfter20Minutes() = assertTrue(phase(12, 40) is ScreenPhase.Normal)

    @Test fun afterIshaNextIsTomorrowFajr() =
        assertEquals(ScreenPhase.Normal(Prayer.FAJR, tomorrowFajr), phase(21, 0))

    @Test fun jeddahDhuhrIsPlausible() {
        val t = PrayerCalculator.compute(date, cfg)
        assertTrue("dhuhr=${t.dhuhr}", t.dhuhr.hour == 11 || t.dhuhr.hour == 12)
        assertTrue("isha 90min after maghrib", java.time.Duration.between(t.maghrib, t.isha).toMinutes() == 90L)
    }
}
