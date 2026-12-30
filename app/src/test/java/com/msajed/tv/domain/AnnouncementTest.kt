package com.msajed.tv.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class AnnouncementTest {
    private val calendar = HijriCalendar()
    private val friday = LocalDate.of(2026, 11, 6)
    private fun Announcement.on(d: LocalDate, c: HijriCalendar = calendar) = isShownOn(d, c)

    @Test fun dailyWeeklyAndStopped() {
        assertTrue(Announcement("أ").on(friday))
        assertFalse(Announcement("أ", AnnouncementDays.Off).on(friday))
        val weekly = Announcement("أ", AnnouncementDays.Weekly(DayOfWeek.FRIDAY))
        assertEquals(listOf(true, false, false, false, false, false, false, true), (0L..7L).map { weekly.on(friday.plusDays(it)) })
    }

    @Test fun hijriDatesReturnEveryYearForTheirLength() {
        val ashura = Announcement("عاشوراء", AnnouncementDays.Hijri(month = 1, day = 9, length = 2))
        for (year in 1448..1452) {
            val ninth = calendar.monthStart(HijriMonth(year, 1))!!.plusDays(8)
            assertEquals("$year", listOf(false, true, true, false), (-1L..2L).map { ashura.on(ninth.plusDays(it)) })
        }
    }

    @Test fun lengthMayCrossIntoTheNextMonthAndYear() {
        val ad = Announcement("أ", AnnouncementDays.Hijri(month = 12, day = 28, length = 5))
        val start = calendar.monthStart(HijriMonth(1448, 12))!!.plusDays(27)
        assertEquals(5, (-10L..20L).count { ad.on(start.plusDays(it)) })
        assertTrue(ad.on(start) && ad.on(start.plusDays(4)))
    }

    @Test fun thirtiethIsTheLastDayOfAShortMonth() {
        val month = generateSequence(HijriMonth(1448, 1)) { it.next() }.first { calendar.lengthOf(it) == 29 }
        val last = calendar.monthStart(month)!!.plusDays(28)
        val ad = Announcement("أ", AnnouncementDays.Hijri(month.month, 30))
        assertEquals(listOf(false, true, false), (-1L..1L).map { ad.on(last.plusDays(it)) })
    }

    @Test fun followsAnAnnouncedMonthStart() {
        val moved = HijriCalendar(corrections = mapOf(HijriMonth(1448, 9) to 1))
        val computed = calendar.monthStart(HijriMonth(1448, 9))!!
        val ad = Announcement("رمضان", AnnouncementDays.Hijri(9, 1))
        assertTrue(ad.on(computed) && !ad.on(computed, moved) && ad.on(computed.plusDays(1), moved))
    }

    @Test fun textAndDaysSurviveEncoding() {
        for (ad in listOf(
            Announcement("درس بعد المغرب | مع الشيخ: يومياً"),
            Announcement("الجمعة", AnnouncementDays.Weekly(DayOfWeek.FRIDAY)),
            Announcement("الأيام البيض", AnnouncementDays.Hijri(7, 13, 3)),
            Announcement("لاحقاً", AnnouncementDays.Off),
            Announcement("كامل الشاشة", fullScreen = true),
            Announcement("كامل;FULL|الشاشة", AnnouncementDays.Hijri(7, 13, 3), fullScreen = true),
        )) assertEquals(ad, Announcement.decode(ad.encode()))
        assertEquals("سطر آخر", Announcement.decode(Announcement("سطر\nآخر").encode())!!.text)
    }

    @Test fun unreadableDaysAreKeptButNotShown() {
        for (line in listOf("MOON:3|نص", "WEEKLY:SOMEDAY|نص", "HIJRI:13:1:1|نص", "HIJRI:1|نص"))
            assertEquals(Announcement("نص", AnnouncementDays.Off), Announcement.decode(line))
        assertNull(Announcement.decode(""))
        assertNull(Announcement.decode("DAILY|  "))
    }
}
