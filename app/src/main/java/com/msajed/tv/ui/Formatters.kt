package com.msajed.tv.ui

import com.msajed.tv.domain.DateStyle
import com.msajed.tv.domain.HijriCalendar
import com.msajed.tv.domain.toHms
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.format.TextStyle
import java.util.Locale

class Formatters(arabicDigits: Boolean, private val calendar: HijriCalendar = HijriCalendar()) {
    private val ar = Locale.forLanguageTag("ar-SA")
    private val style = if (arabicDigits) DecimalStyle.of(ar) else DecimalStyle.STANDARD

    private val clock = DateTimeFormatter.ofPattern("h:mm", ar).withDecimalStyle(style)
    private val ampm = DateTimeFormatter.ofPattern("a", ar)
    private val time = DateTimeFormatter.ofPattern("h:mm", ar).withDecimalStyle(style)
    private val dayName = DateTimeFormatter.ofPattern("EEEE", ar)
    private val monthName = DateTimeFormatter.ofPattern("MMMM", ar)
    private val dayMonth = DateTimeFormatter.ofPattern("EEEE d MMMM", ar).withDecimalStyle(style)

    fun clock(t: ZonedDateTime): String = clock.format(t)
    fun amPm(t: ZonedDateTime): String = ampm.format(t)
    fun time(t: ZonedDateTime): String = time.format(t)
    fun dayName(d: LocalDate): String = dayName.format(d)
    fun dayName(d: DayOfWeek): String = d.getDisplayName(TextStyle.FULL, ar)
    fun gregorian(d: LocalDate, style: DateStyle = DateStyle.NAME): String =
        date(d.dayOfMonth, monthName.format(d), d.monthValue, d.year, style) + " م"
    fun dayMonth(d: LocalDate): String = dayMonth.format(d)
    fun timeOfDay(t: LocalTime): String = "${time.format(t)} ${ampm.format(t)}"
    fun hijri(d: LocalDate, style: DateStyle = DateStyle.NAME): String =
        calendar.fromGregorian(d)?.let { date(it.day, it.yearMonth.arabic, it.month, it.year, style) + " هـ" }.orEmpty()

    /** The right-to-left mark before each slash keeps the day on the right, as Arabic dates are read. */
    private fun date(day: Int, monthName: String, month: Int, year: Int, style: DateStyle) = when (style) {
        DateStyle.NAME -> "${number(day)} $monthName ${number(year)}"
        DateStyle.NUMBERS -> "${number(day)}\u200F/${number(month)}\u200F/${number(year)}"
        DateStyle.NAME_AND_NUMBER -> "${number(day)} $monthName (${number(month)}) ${number(year)}"
    }

    private val digits = if (arabicDigits) "٠١٢٣٤٥٦٧٨٩" else "0123456789"

    fun number(n: Int): String = localize(n.toString())

    /** [two]: the dual, "دقيقتين" after a preposition. */
    fun minutes(n: Int, two: String = "دقيقتان"): String = counted(n, "دقيقة", two, "دقائق", "دقيقة")

    /** Whole minutes in words, the rest in seconds. */
    fun seconds(n: Int): String = listOfNotNull(
        (n / 60).takeIf { it > 0 }?.let { minutes(it) },
        (n % 60).takeIf { it > 0 }?.let { counted(it, "ثانية", "ثانيتان", "ثوانٍ", "ثانية") },
    ).joinToString(" و")

    fun days(n: Int): String = counted(n, "يوم واحد", "يومان", "أيام", "يوماً")

    fun countdown(d: Duration): String {
        val (h, m, s) = d.toHms()
        val raw = if (h > 0) "%d:%02d:%02d".format(Locale.ROOT, h, m, s)
        else "%02d:%02d".format(Locale.ROOT, m, s)
        return localize(raw)
    }

    /**
     * Time left on the main screen, in words: whole minutes (rounded up) so nothing ticks every
     * second; seconds appear only in the last minute. [after]: the words follow "بعد".
     */
    fun remaining(d: Duration, after: Boolean = false): String {
        val two = if (after) "تين" else "تان"
        val total = (d.seconds + if (d.nano > 0) 1 else 0).coerceAtLeast(0)
        if (total < 60) return counted(total.toInt(), "ثانية", "ثاني$two", "ثوانٍ", "ثانية")
        val minutes = ((total + 59) / 60).toInt()
        val parts = listOfNotNull(
            (minutes / 60).takeIf { it > 0 }?.let { counted(it, "ساعة", "ساع$two", "ساعات", "ساعة") },
            (minutes % 60).takeIf { it > 0 }?.let { counted(it, "دقيقة", "دقيق$two", "دقائق", "دقيقة") },
        )
        return parts.joinToString(" و")
    }

    /** Arabic counted noun: 1 and 2 take no number, 3–10 plural, 11+ singular. */
    fun counted(n: Int, one: String, two: String, few: String, many: String) = when (n) {
        1 -> one
        2 -> two
        in 3..10 -> "${number(n)} $few"
        else -> "${number(n)} $many"
    }

    /** A version, a phone number: only the shape of the digits changes. */
    fun digits(raw: String): String = localize(raw)

    private fun localize(raw: String) =
        raw.map { if (it.isDigit()) digits[it - '0'] else it }.joinToString("")
}
