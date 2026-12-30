package com.msajed.tv.data

import com.msajed.tv.domain.Prayer
import org.junit.Assert.*
import org.junit.Test

class ContentTest {
    @Test fun everyTextAfterThePrayerNamesItsSource() {
        Prayer.entries.forEach { p -> assertTrue(Content.afterPrayer(p).all { it.source.isNotBlank() && it.text.isNotBlank() }) }
    }

    @Test fun onlyFajrAndMaghribHaveMore() {
        val common = Content.afterPrayer(Prayer.DHUHR)
        assertEquals(common, Content.afterPrayer(Prayer.ASR))
        assertEquals(common, Content.afterPrayer(Prayer.ISHA))
        assertEquals(common.size + 2, Content.afterPrayer(Prayer.FAJR).size)
        assertEquals(common.size + 1, Content.afterPrayer(Prayer.MAGHRIB).size)
    }

    @Test fun suggestedMinutesShowEveryText() {
        Prayer.entries.forEach { p ->
            assertTrue(Content.afterPrayer(p).sumOf { it.seconds } <= Content.afterPrayerMinutes * 60)
        }
        assertTrue(Content.afterPrayerMinutes in 5..7)
    }
}
