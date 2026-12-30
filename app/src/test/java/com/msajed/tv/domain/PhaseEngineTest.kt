package com.msajed.tv.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class PhaseEngineTest {

    private val zone = ZoneId.of("Asia/Riyadh")

    private fun dayOf(date: LocalDate): DayTimes {
        fun at(h: Int, m: Int) = ZonedDateTime.of(date, LocalTime.of(h, m), zone)
        return DayTimes(
            date = date,
            fajr = at(5, 0), sunrise = at(6, 20), dhuhr = at(12, 0),
            asr = at(15, 10), maghrib = at(17, 40), isha = at(19, 10),
        )
    }

    private val monday = LocalDate.of(2026, 11, 2)
    private val friday = LocalDate.of(2026, 11, 6)
    private val cfg = MosqueConfig()

    private fun phase(date: LocalDate, h: Int, m: Int, c: MosqueConfig = cfg): ScreenPhase {
        val day = dayOf(date)
        return PhaseEngine.phaseAt(
            ZonedDateTime.of(date, LocalTime.of(h, m), zone), day, day.fajr.plusDays(1), c,
        )
    }

    @Test fun normalBeforeDhuhr() {
        val p = phase(monday, 10, 0)
        assertEquals(ScreenPhase.Normal(Prayer.DHUHR, dayOf(monday).dhuhr), p)
    }

    @Test fun preAdhan() = assertTrue(phase(monday, 11, 57) is ScreenPhase.PreAdhan)
    @Test fun adhan() = assertTrue(phase(monday, 12, 1) is ScreenPhase.Adhan)
    @Test fun iqamaCountdown() = assertTrue(phase(monday, 12, 10) is ScreenPhase.IqamaCountdown)
    @Test fun inPrayer() = assertTrue(phase(monday, 12, 25) is ScreenPhase.InPrayer)
    @Test fun backToNormalAfter20Minutes() = assertTrue(phase(monday, 12, 40) is ScreenPhase.Normal)

    @Test fun maghribShortIqama() {
        assertTrue(phase(monday, 17, 45) is ScreenPhase.IqamaCountdown)
        assertTrue(phase(monday, 17, 50) is ScreenPhase.InPrayer)
    }

    @Test fun afterIshaNextIsTomorrowFajr() {
        val p = phase(monday, 21, 0)
        assertEquals(ScreenPhase.Normal(Prayer.FAJR, dayOf(monday).fajr.plusDays(1)), p)
    }

    @Test fun fridayKhutbahThenPrayer() {
        assertTrue(phase(friday, 12, 0) is ScreenPhase.Adhan)
        assertTrue(phase(friday, 12, 10) is ScreenPhase.Khutbah)
        assertTrue(phase(friday, 12, 35) is ScreenPhase.InPrayer)
        assertTrue(phase(friday, 12, 55) is ScreenPhase.Normal)
        assertEquals("الجمعة", dayOf(friday).nameOf(Prayer.DHUHR))
        assertEquals("الظهر", dayOf(monday).nameOf(Prayer.DHUHR))
    }

    @Test fun adhkarOnlyWhenEnabled() {
        assertTrue(phase(monday, 12, 42) is ScreenPhase.Normal)
        val withAdhkar = cfg.copy(postPrayerAdhkarMinutes = 5)
        assertTrue(phase(monday, 12, 42, withAdhkar) is ScreenPhase.AfterPrayer)
        assertTrue(phase(monday, 12, 46, withAdhkar) is ScreenPhase.Normal)
    }

    @Test fun clockGuard() {
        assertFalse(PhaseEngine.isClockPlausible(ZonedDateTime.of(2000, 1, 1, 0, 0, 0, 0, zone)))
        assertTrue(PhaseEngine.isClockPlausible(ZonedDateTime.of(2026, 11, 2, 0, 0, 0, 0, zone)))
    }

    @Test fun deviceZoneCheck() {
        val now = ZonedDateTime.of(2026, 11, 2, 12, 0, 0, 0, zone)
        assertTrue(PhaseEngine.isDeviceZoneCorrect(now, zone))
        assertTrue(PhaseEngine.isDeviceZoneCorrect(now, ZoneId.of("Asia/Kuwait"))) // same UTC+3
        assertFalse(PhaseEngine.isDeviceZoneCorrect(now, ZoneId.of("UTC")))
        assertFalse(PhaseEngine.isDeviceZoneCorrect(now, ZoneId.of("Asia/Dubai")))
    }

    @Test fun implausibleFutureDateIsRejected() {
        assertFalse(PhaseEngine.isClockPlausible(ZonedDateTime.of(9999, 1, 1, 0, 0, 0, 0, zone)))
    }

    @Test fun longMaghribCannotHideIshaOrResumeAfterIt() {
        val c = cfg.copy(iqamaMinutes = cfg.iqamaMinutes + (Prayer.MAGHRIB to 60),
            prayerMinutes = Prayer.entries.associateWith { 60 }, postPrayerAdhkarMinutes = 30)
        assertEquals(Prayer.ISHA, (phase(monday, 19, 6, c) as ScreenPhase.PreAdhan).prayer)
        assertEquals(Prayer.ISHA, (phase(monday, 19, 10, c) as ScreenPhase.Adhan).prayer)
        assertEquals(Prayer.ISHA, (phase(monday, 19, 20, c) as ScreenPhase.IqamaCountdown).prayer)
        assertEquals(Prayer.ISHA, (phase(monday, 19, 30, c) as ScreenPhase.InPrayer).prayer)
        assertTrue(phase(monday, 21, 0, c) is ScreenPhase.Normal)
    }

    @Test fun overlapBoundaryWorksWithPreAdhanDisabled() {
        val c = cfg.copy(preAdhanMinutes = 0, iqamaMinutes = cfg.iqamaMinutes + (Prayer.MAGHRIB to 60), prayerMinutes = mapOf(Prayer.MAGHRIB to 60))
        assertEquals(Prayer.MAGHRIB, (phase(monday, 19, 9, c) as ScreenPhase.InPrayer).prayer)
        assertEquals(Prayer.ISHA, (phase(monday, 19, 10, c) as ScreenPhase.Adhan).prayer)
    }

    @Test fun jeddahUmmAlQura() {
        val t = PrayerCalculator.compute(monday, cfg)
        assertTrue("dhuhr=${t.dhuhr}", t.dhuhr.hour == 11 || t.dhuhr.hour == 12)
        assertEquals(90L, Duration.between(t.maghrib, t.isha).toMinutes())
    }

    @Test fun ramadanIshaIs120() {
        // 1 Ramadan 1448 AH ≈ Feb 2027 (Umm al-Qura); find it via HijrahDate to stay calendar-exact.
        val ramadanDay = java.time.chrono.HijrahDate.of(1448, 9, 10).let { LocalDate.from(it) }
        assertTrue(PrayerCalculator.isRamadan(ramadanDay))
        val t = PrayerCalculator.compute(ramadanDay, cfg)
        assertEquals(120L, Duration.between(t.maghrib, t.isha).toMinutes())
    }

    @Test fun hijriOffsetMovesRamadan() {
        // Moon sighting one day earlier than Umm al-Qura: offset +1 must start Ramadan (and Isha +30) a day early.
        val eve = LocalDate.from(java.time.chrono.HijrahDate.of(1448, 9, 1)).minusDays(1)
        assertFalse(PrayerCalculator.isRamadan(eve))
        assertTrue(PrayerCalculator.isRamadan(eve, HijriCalendar(offsetDays = 1)))
        val t = PrayerCalculator.compute(eve, cfg.copy(hijriOffsetDays = 1))
        assertEquals(120L, Duration.between(t.maghrib, t.isha).toMinutes())
    }

    @Test fun eachPrayerHasItsOwnDuration() {
        val c = cfg.copy(prayerMinutes = mapOf(Prayer.DHUHR to 10, Prayer.ISHA to 40), jumuahPrayerMinutes = 15)
        assertTrue(phase(monday, 12, 29, c) is ScreenPhase.InPrayer)
        assertTrue(phase(monday, 12, 30, c) is ScreenPhase.Normal)
        assertTrue(phase(monday, 20, 9, c) is ScreenPhase.InPrayer)
        assertTrue(phase(monday, 20, 10, c) is ScreenPhase.Normal)
        assertTrue(phase(monday, 15, 49, c) is ScreenPhase.InPrayer) // Asr keeps the default 20
        assertTrue(phase(friday, 12, 44, c) is ScreenPhase.InPrayer) // Friday: khutbah 30, prayer 15
        assertTrue(phase(friday, 12, 45, c) is ScreenPhase.Normal)
    }

    @Test fun fixedIqamaTime() {
        val c = cfg.copy(iqamaFixed = mapOf(Prayer.DHUHR to LocalTime.of(12, 30), Prayer.ASR to LocalTime.of(15, 10)))
        val day = dayOf(monday)
        assertEquals(LocalTime.of(12, 30), c.iqamaAt(Prayer.DHUHR, day).toLocalTime())
        assertTrue(phase(monday, 12, 29, c) is ScreenPhase.IqamaCountdown)
        assertTrue(phase(monday, 12, 30, c) is ScreenPhase.InPrayer)
        // Not after the adhan (15:10): that day uses the minutes.
        assertEquals(LocalTime.of(15, 30), c.iqamaAt(Prayer.ASR, day).toLocalTime())
        // Friday keeps adhan + khutbah.
        assertEquals(LocalTime.of(12, 30), c.copy(iqamaFixed = mapOf(Prayer.DHUHR to LocalTime.of(13, 0)))
            .iqamaAt(Prayer.DHUHR, dayOf(friday)).toLocalTime())
    }

    @Test fun announcedRamadanStartMovesIshaForThatDayOnly() {
        val ramadan = HijriMonth(1448, 9)
        val computedStart = HijriCalendar().monthStart(ramadan)!!
        val days = listOf(-1, 1).first { HijriCalendar().withMonthStart(ramadan, it) != null }
        val moved = cfg.copy(monthCorrections = HijriCalendar().withMonthStart(ramadan, days)!!)
        val edge = if (days == 1) computedStart else computedStart.minusDays(1)
        val interval = { d: LocalDate, c: MosqueConfig ->
            PrayerCalculator.compute(d, c).let { Duration.between(it.maghrib, it.isha).toMinutes() }
        }
        assertEquals(if (days == 1) 90L else 120L, interval(edge, moved))
        assertEquals(if (days == 1) 120L else 90L, interval(edge, cfg))
        assertEquals(120L, interval(computedStart.plusDays(10), moved))
    }

    @Test fun adjustmentsApplied() {
        val base = PrayerCalculator.compute(monday, cfg)
        val adj = PrayerCalculator.compute(monday, cfg.copy(adjustments = mapOf(Prayer.FAJR to 2)))
        assertEquals(2L, Duration.between(base.fajr, adj.fajr).toMinutes())
    }

    @Test fun morningAndEveningAdhkarFollowFajrAndAsrOnly() {
        val c = cfg.copy(postPrayerAdhkarMinutes = 5, dayAdhkarMinutes = 9)
        // Fajr 5:00, iqama 5:25, prayer until 5:45, its adhkar until 5:50.
        assertTrue(phase(monday, 5, 49, c) is ScreenPhase.AfterPrayer)
        assertEquals(true, (phase(monday, 5, 50, c) as ScreenPhase.DayAdhkar).morning)
        assertTrue(phase(monday, 5, 58, c) is ScreenPhase.DayAdhkar)
        assertTrue(phase(monday, 5, 59, c) is ScreenPhase.Normal)
        // Asr 15:10, iqama 15:30, prayer until 15:50, its adhkar until 15:55.
        assertEquals(false, (phase(monday, 15, 55, c) as ScreenPhase.DayAdhkar).morning)
        assertTrue(phase(monday, 12, 46, c) is ScreenPhase.Normal)
        assertTrue(phase(monday, 5, 50) is ScreenPhase.Normal)
        // However long, they never cover the next adhan.
        assertTrue(phase(monday, 17, 36, c.copy(dayAdhkarMinutes = 200)) is ScreenPhase.PreAdhan)
    }

    @Test fun restsAtNightUntilAnHourBeforeFajr() {
        val c = cfg.copy(nightRestMinutes = 90) // Isha 19:10, Fajr 5:00
        assertTrue(phase(monday, 20, 39, c) is ScreenPhase.Normal)
        assertEquals(ScreenPhase.Rest(Prayer.FAJR, dayOf(monday).fajr.plusDays(1)), phase(monday, 20, 40, c))
        assertTrue(phase(monday, 23, 59, c) is ScreenPhase.Rest)
        assertEquals(ScreenPhase.Rest(Prayer.FAJR, dayOf(monday).fajr), phase(monday, 0, 0, c))
        assertTrue(phase(monday, 3, 59, c) is ScreenPhase.Rest)
        assertTrue(phase(monday, 4, 0, c) is ScreenPhase.Normal)
        assertTrue(phase(monday, 10, 0, c) is ScreenPhase.Normal)
        assertTrue(phase(monday, 23, 0) is ScreenPhase.Normal)
    }

    @Test fun nightRestNeverCoversTheIshaScreensAndMayStartAfterMidnight() {
        val c = cfg.copy(nightRestMinutes = 30, postPrayerAdhkarMinutes = 10) // prayer to 19:50, adhkar to 20:00
        assertTrue(phase(monday, 19, 45, c) is ScreenPhase.InPrayer)
        assertTrue(phase(monday, 19, 55, c) is ScreenPhase.AfterPrayer)
        assertTrue(phase(monday, 20, 0, c) is ScreenPhase.Rest)
        // Isha at 22:00 and 240 minutes: the rest begins at 2:00 of the next day.
        val late = dayOf(monday).let { it.copy(isha = it.isha.withHour(22).withMinute(0)) }
        fun at(h: Int, m: Int) = PhaseEngine.phaseAt(late.fajr.withHour(h).withMinute(m), late, late.fajr.plusDays(1), cfg.copy(nightRestMinutes = 240))
        assertTrue(at(23, 59) is ScreenPhase.Normal)
        assertTrue(at(1, 59) is ScreenPhase.Normal)
        assertTrue(at(2, 0) is ScreenPhase.Rest)
    }

    @Test fun restsInTheMorningExceptOnFridayAndEid() {
        val c = cfg.copy(morningRestMinutes = 30) // sunrise 6:20, Dhuhr 12:00
        assertTrue(phase(monday, 6, 49, c) is ScreenPhase.Normal)
        assertEquals(ScreenPhase.Rest(Prayer.DHUHR, dayOf(monday).dhuhr), phase(monday, 6, 50, c))
        assertTrue(phase(monday, 10, 59, c) is ScreenPhase.Rest)
        assertTrue(phase(monday, 11, 0, c) is ScreenPhase.Normal)
        assertTrue(phase(monday, 14, 30, c) is ScreenPhase.Normal)
        assertTrue(phase(friday, 9, 0, c) is ScreenPhase.Normal)
        val eid = cfg.hijri.monthStart(HijriMonth(1448, 10))!!
        assertTrue(phase(eid, 9, 0, c) is ScreenPhase.Normal)
        assertTrue(phase(eid.plusDays(if (eid.plusDays(1).dayOfWeek == java.time.DayOfWeek.FRIDAY) 2L else 1L), 9, 0, c) is ScreenPhase.Rest)
    }
}
