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

    @Test fun morningAndEveningTextsNameTheirSource() {
        val (morning, evening) = listOf(true, false).map { Content.dayAdhkar(it) }
        assertTrue((morning + evening).all { it.source.isNotBlank() && it.text.isNotBlank() })
        assertTrue(morning.none { "أَمْسَى الْمُلْكُ" in it.text } && evening.none { "أَصْبَحَ الْمُلْكُ" in it.text })
        assertEquals(morning.size, morning.toSet().size)
        assertTrue(listOf(morning, evening).all { list -> list.sumOf { it.seconds } <= Content.dayAdhkarMinutes * 60 })
        assertTrue(Content.dayAdhkarMinutes in 7..11)
    }

    @Test fun suggestedMinutesShowEveryText() {
        Prayer.entries.forEach { p ->
            assertTrue(Content.afterPrayer(p).sumOf { it.seconds } <= Content.afterPrayerMinutes * 60)
        }
        assertTrue(Content.afterPrayerMinutes in 5..7)
    }
}
