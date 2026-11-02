package com.msajed.tv.domain

import com.msajed.tv.data.Cities
import org.junit.Assert.*
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

/** Invariants across all bundled cities. These are NOT a substitute for an official timetable. */
class PrayerCalendarTest {
    @Test fun allCitiesAcrossSeasonsHaveOrderedLocalTimesAndCorrectIshaInterval() {
        for (city in Cities.saudi) for (month in 1..12) {
            val date = LocalDate.of(2027, month, 15)
            val cfg = MosqueConfig(latitude = city.latitude, longitude = city.longitude)
            val day = PrayerCalculator.compute(date, cfg)
            val times = listOf(day.fajr, day.sunrise, day.dhuhr, day.asr, day.maghrib, day.isha)
            assertTrue("${city.name} $date", times.zipWithNext().all { (a, b) -> a < b })
            assertTrue(times.all { it.toLocalDate() == date && it.offset.totalSeconds == 10800 })
            assertEquals(if (PrayerCalculator.isRamadan(date)) 120L else 90L, Duration.between(day.maghrib, day.isha).toMinutes())
        }
    }
}
