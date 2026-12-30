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
        assertEquals("ساعتين ودقيقتين", f.remaining(Duration.ofMinutes(122), after = true))
        assertEquals("ثانيتين", f.remaining(Duration.ofSeconds(2), after = true))
    }

    @Test fun hijriDateFollowsTheCalendar() {
        val day = java.time.LocalDate.of(2026, 12, 30)
        val h = java.time.chrono.HijrahDate.from(day)
        val number = h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
        assertEquals("$number رجب 1448 هـ", f.hijri(day))
        assertEquals("${number + 1} رجب 1448 هـ",
            Formatters(false, com.msajed.tv.domain.HijriCalendar(offsetDays = 1)).hijri(day))
    }

    @Test fun dateStyles() {
        val day = java.time.LocalDate.of(2026, 12, 30) // 21 Rajab 1448
        assertEquals(listOf("21 رجب 1448 هـ", "21\u200F/7\u200F/1448 هـ", "21 رجب (7) 1448 هـ"),
            com.msajed.tv.domain.DateStyle.entries.map { f.hijri(day, it) })
        assertEquals(listOf("30 ديسمبر 2026 م", "30\u200F/12\u200F/2026 م", "30 ديسمبر (12) 2026 م"),
            com.msajed.tv.domain.DateStyle.entries.map { f.gregorian(day, it) })
        assertEquals("الأربعاء", f.dayName(day))
    }

    @Test fun arabicDigits() =
        assertEquals("٢٥ دقيقة", Formatters(arabicDigits = true).remaining(Duration.ofMinutes(25)))

    @Test fun countedMinutesAndDays() {
        val f = Formatters(arabicDigits = true)
        assertEquals(listOf("٠ دقيقة", "دقيقة", "دقيقتان", "٥ دقائق", "١٠ دقائق", "٢٠ دقيقة"), listOf(0, 1, 2, 5, 10, 20).map { f.minutes(it) })
        assertEquals("دقيقتين", f.minutes(2, "دقيقتين"))
        assertEquals(listOf("يوم واحد", "يومان", "٣ أيام", "٣٠ يوماً"), listOf(1, 2, 3, 30).map { f.days(it) })
    }
}
