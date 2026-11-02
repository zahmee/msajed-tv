package com.msajed.tv.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class FormattersTest {

    private val f = Formatters(arabicDigits = false)
    private fun left(seconds: Long) = f.remaining(Duration.ofSeconds(seconds))

    @Test fun secondsOnlyInLastMinute() {
        assertEquals("ثانية", left(1))
        assertEquals("ثانيتان", left(2))
        assertEquals("5 ثوانٍ", left(5))
        assertEquals("45 ثانية", left(45))
        assertEquals("دقيقة", left(60))
    }

    @Test fun minutesRoundUp() {
        assertEquals("دقيقتان", left(61))
        assertEquals("5 دقائق", left(5 * 60))
        assertEquals("43 دقيقة", left(42 * 60 + 10))
    }

    @Test fun hoursAndMinutes() {
        assertEquals("ساعة", left(3600))
        assertEquals("ساعة و3 دقائق", left(63 * 60))
        assertEquals("ساعتان و15 دقيقة", left((2 * 60 + 15) * 60))
        assertEquals("11 ساعة", left(11 * 3600))
    }

    @Test fun arabicDigits() =
        assertEquals("٢٥ دقيقة", Formatters(arabicDigits = true).remaining(Duration.ofMinutes(25)))
}
