package com.msajed.tv.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

enum class Prayer(val arabic: String) {
    FAJR("الفجر"),
    DHUHR("الظهر"),
    ASR("العصر"),
    MAGHRIB("المغرب"),
    ISHA("العشاء"),
}

enum class DisplayStyle(val arabic: String, val description: String) {
    CLASSIC("التراثية", "أخضر وذهبي • ساعة وسطية وصف للمواقيت"),
    NIGHT("الليلية", "أزرق داكن • ساعة كبيرة وجدول جانبي"),
    LIGHT("المضيئة", "عاجي وزيتي • بطاقات وجدول واضح"),
}

/** Times for one day, already converted to the mosque's time zone. */
data class DayTimes(
    val date: LocalDate,
    val fajr: ZonedDateTime,
    val sunrise: ZonedDateTime,
    val dhuhr: ZonedDateTime,
    val asr: ZonedDateTime,
    val maghrib: ZonedDateTime,
    val isha: ZonedDateTime,
) {
    val isFriday: Boolean get() = date.dayOfWeek == DayOfWeek.FRIDAY

    fun adhanOf(p: Prayer): ZonedDateTime = when (p) {
        Prayer.FAJR -> fajr
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
    }

    /** Display name: Dhuhr becomes Jumuah on Fridays. */
    fun nameOf(p: Prayer): String = if (isFriday && p == Prayer.DHUHR) "الجمعة" else p.arabic
}

/**
 * Per-mosque settings, stored on the device (DataStore).
 * Defaults are a sensible starting point for a Saudi mosque.
 */
data class MosqueConfig(
    val mosqueName: String = "مسجد",
    val cityName: String = "جدة",
    val latitude: Double = 21.5433,
    val longitude: Double = 39.1728,
    val zoneId: ZoneId = ZoneId.of("Asia/Riyadh"),
    /** Minutes between adhan and iqama, per prayer. */
    val iqamaMinutes: Map<Prayer, Int> = mapOf(
        Prayer.FAJR to 25,
        Prayer.DHUHR to 20,
        Prayer.ASR to 20,
        Prayer.MAGHRIB to 10,
        Prayer.ISHA to 20,
    ),
    /** Friday: minutes from adhan until the prayer starts (khutbah duration). */
    val jumuahMinutes: Int = 30,
    /** Show supplications this many minutes before adhan. */
    val preAdhanMinutes: Int = 5,
    /** How long the "adhan now" screen stays up. Clamped to the iqama interval. */
    val adhanDisplayMinutes: Int = 3,
    /** Clock-only screen duration after iqama. */
    val inPrayerMinutes: Int = 20,
    /** Post-prayer adhkar screen after the prayer screen ends. 0 = off. */
    val postPrayerAdhkarMinutes: Int = 0,
    /** Extra minutes added to Isha during Ramadan (Umm al-Qura: 90 → 120). */
    val ramadanIshaExtraMinutes: Int = 30,
    /** Manual per-prayer corrections in minutes (to match the official calendar exactly). */
    val adjustments: Map<Prayer, Int> = emptyMap(),
    /** Shift the displayed Hijri date (moon-sighting announcements). */
    val hijriOffsetDays: Int = 0,
    val useArabicDigits: Boolean = true,
    val displayStyle: DisplayStyle = DisplayStyle.CLASSIC,
) {
    fun iqamaOf(p: Prayer) = iqamaMinutes[p] ?: 20
}
