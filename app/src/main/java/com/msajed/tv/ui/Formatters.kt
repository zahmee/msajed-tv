package com.msajed.tv.ui

import com.msajed.tv.domain.toHms
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale

class Formatters(arabicDigits: Boolean, private val hijriOffsetDays: Int = 0) {
    private val ar = Locale.forLanguageTag("ar-SA")
    private val style = if (arabicDigits) DecimalStyle.of(ar) else DecimalStyle.STANDARD

    private val clock = DateTimeFormatter.ofPattern("h:mm", ar).withDecimalStyle(style)
    private val seconds = DateTimeFormatter.ofPattern("ss", ar).withDecimalStyle(style)
    private val ampm = DateTimeFormatter.ofPattern("a", ar)
    private val time = DateTimeFormatter.ofPattern("h:mm", ar).withDecimalStyle(style)
    private val gregorian = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", ar).withDecimalStyle(style)
    private val hijri = DateTimeFormatter.ofPattern("d MMMM yyyy", ar).withDecimalStyle(style)

    fun clock(t: ZonedDateTime): String = clock.format(t)
    fun seconds(t: ZonedDateTime): String = seconds.format(t)
    fun amPm(t: ZonedDateTime): String = ampm.format(t)
    fun time(t: ZonedDateTime): String = time.format(t)
    fun gregorian(d: LocalDate): String = gregorian.format(d)
    fun hijri(d: LocalDate): String =
        hijri.format(HijrahDate.from(d.plusDays(hijriOffsetDays.toLong()))) + " هـ"

    private val digits = if (arabicDigits) "٠١٢٣٤٥٦٧٨٩" else "0123456789"

    fun number(n: Int): String = localize(n.toString())

    fun countdown(d: Duration): String {
        val (h, m, s) = d.toHms()
        val raw = if (h > 0) "%d:%02d:%02d".format(Locale.ROOT, h, m, s)
        else "%02d:%02d".format(Locale.ROOT, m, s)
        return localize(raw)
    }

    private fun localize(raw: String) =
        raw.map { if (it.isDigit()) digits[it - '0'] else it }.joinToString("")
}
