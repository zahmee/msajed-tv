package com.msajed.tv.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ScreenCareTest {
    private val start = 30_000_000L // minutes since 1970: January 2027

    @Test fun thePictureMovesOneStepAtATimeAndStaysInsideItsMargin() {
        val day = (0 until 24 * 60).map { ScreenCare.shift(start + it) }
        day.zipWithNext { a, b -> assertTrue(abs(a.first - b.first) <= 1 && abs(a.second - b.second) <= 1) }
        assertEquals((-ScreenCare.MAX_SHIFT..ScreenCare.MAX_SHIFT).toSet(), day.map { it.first }.toSet())
        assertEquals((-ScreenCare.MAX_SHIFT..ScreenCare.MAX_SHIFT).toSet(), day.map { it.second }.toSet())
        assertTrue("the same few places all day", day.toSet().size > 60)
    }

    @Test fun theTextsOfTheDarkScreenNeverShareARowAndMoveEveryTwoMinutes() {
        for (minute in start until start + 1000 step 2) {
            val spots = ScreenCare.spots(minute)
            assertEquals(listOf(0, 1, 2), spots.map { it.item }.sorted())
            assertTrue(spots.all { it.x in -1f..1f && it.y in -1f..1f })
            assertEquals(spots, ScreenCare.spots(minute + 1))
            val next = ScreenCare.spots(minute + 2)
            assertTrue("a text stayed in its row", spots.indices.all { spots[it].item != next[it].item })
        }
    }

    @Test fun overANightTheClockIsSeenAllOverTheScreen() {
        val seen = (0 until 8 * 60).map { m ->
            val spots = ScreenCare.spots(start + m)
            val row = spots.indexOfFirst { it.item == 0 }
            row to ((spots[row].x + 1) * 1.999f).toInt()
        }.groupingBy { it }.eachCount()
        assertEquals(12, seen.size) // three rows, four parts of each
        assertTrue(seen.values.all { it < 8 * 60 / 5 })
    }
}
