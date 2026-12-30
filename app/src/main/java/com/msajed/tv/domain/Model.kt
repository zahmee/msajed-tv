package com.msajed.tv.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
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
    CLASSIC("التراثية", "ساعة في محراب أخضر وذهبي، وأسفلها صف المواقيت"),
    NIGHT("الليلية", "أزرق داكن • ساعة كبيرة وجدول جانبي"),
    LIGHT("المضيئة", "عاجي وزيتي • بطاقات وجدول واضح"),
    RIWAQ("الرواق", "ستة عقود بلون الحجر، وبجوار الساعة موعد الأذان القادم"),
    ZELLIJ("الزليج", "لوحة خزفية للساعة بجوار سجل الأذان والإقامة"),
    RIWAQ_CRESCENT("رواق الهلال", "هلال فضي ونجوم فوق عقود كحلية"),
    RIWAQ_MINARET("رواق المنارة", "قبّة ومئذنتان بالذهب فوق عقود خضراء داكنة"),
    RIWAQ_LANTERN("رواق الفانوس", "فانوس نحاسي مضيء فوق عقود بنفسجية داكنة"),
}

/** How a date is written; the Hijri and the Gregorian one are chosen separately. */
enum class DateStyle {
    /** 21 Rajab 1448 */
    NAME,
    /** 21/7/1448 */
    NUMBERS,
    /** 21 Rajab (7) 1448 */
    NAME_AND_NUMBER,
}

/** The texts at the top of the display whose size can be changed. */
enum class HeaderText(val arabic: String) {
    MOSQUE("اسم المسجد"),
    CITY("المدينة أو الموقع"),
    DAY("اسم اليوم"),
    HIJRI("التاريخ الهجري"),
    GREGORIAN("التاريخ الميلادي"),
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
    /** Place name shown under the mosque's name: a town, «الحي، المدينة», or typed by hand. */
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
    /** Prayers whose iqama is at a set clock time instead of [iqamaMinutes] after the adhan. */
    val iqamaFixed: Map<Prayer, LocalTime> = emptyMap(),
    /** Friday: minutes from adhan until the prayer starts (khutbah duration). */
    val jumuahMinutes: Int = 30,
    /** Show supplications this many minutes before adhan. */
    val preAdhanMinutes: Int = 5,
    /** How long the "adhan now" screen stays up. Clamped to the iqama interval. */
    val adhanDisplayMinutes: Int = 3,
    /** Clock-only screen duration after iqama, per prayer. */
    val prayerMinutes: Map<Prayer, Int> = emptyMap(),
    /** The same for the Friday prayer, after the khutbah. */
    val jumuahPrayerMinutes: Int = DEFAULT_PRAYER_MINUTES,
    /** Post-prayer adhkar screen after the prayer screen ends. 0 = off. */
    val postPrayerAdhkarMinutes: Int = 0,
    /** Morning adhkar after Fajr and evening adhkar after Asr, once the screens above end. 0 = off. */
    val dayAdhkarMinutes: Int = 0,
    /** Extra minutes added to Isha during Ramadan (Umm al-Qura: 90 → 120). */
    val ramadanIshaExtraMinutes: Int = 30,
    /** Manual per-prayer corrections in minutes (to match the official calendar exactly). */
    val adjustments: Map<Prayer, Int> = emptyMap(),
    /** Shift the displayed Hijri date (moon-sighting announcements). */
    val hijriOffsetDays: Int = 0,
    /** Months whose first day was announced a day after (+1) or before (-1) the computed one. */
    val monthCorrections: Map<HijriMonth, Int> = emptyMap(),
    val useArabicDigits: Boolean = true,
    val displayStyle: DisplayStyle = DisplayStyle.CLASSIC,
    val hijriStyle: DateStyle = DateStyle.NAME,
    val gregorianStyle: DateStyle = DateStyle.NAME,
    /** Size of each header text in percent of the design's own; 100 when absent. */
    val textPercents: Map<HeaderText, Int> = emptyMap(),
    /** Messages of the mosque, in the order they take turns. */
    val announcements: List<Announcement> = emptyList(),
    /** The bar reminds of a recommended fast the evening before. */
    val fastingReminders: Boolean = false,
    /** Eid prayer, in minutes after sunrise; the bar shows its time. 0 = off. */
    val eidPrayerMinutes: Int = 0,
    /** How long the home screen stays before the next full-screen message or picture, and how long that one does. */
    val homeSeconds: Int = 60,
    val slideSeconds: Int = 15,
    /** The bar shows the times of Duha in the morning, of midnight and of the last third of the night after Isha. */
    val extraTimes: Boolean = false,
    /** A dark screen while the mosque is empty, from this many minutes after the adhan of Isha. 0 = off. */
    val nightRestMinutes: Int = 0,
    /** The same from this many minutes after sunrise. 0 = off. */
    val morningRestMinutes: Int = 0,
    /** What the dark screen shows besides the clock: the next adhan, and the day with its Hijri date. */
    val restShowsNext: Boolean = true,
    val restShowsDate: Boolean = true,
    /** A short sound a minute before the iqama: phones off. */
    val phoneChime: Boolean = false,
    /** The bar at the bottom that fills, from blue to red, until the next adhan. */
    val approachBar: Boolean = true,
    /** Moves the picture a little every few minutes, against burn-in. */
    val pixelShift: Boolean = true,
) {
    val hijri: HijriCalendar get() = HijriCalendar(hijriOffsetDays, monthCorrections)

    fun textPercent(t: HeaderText) = (textPercents[t] ?: 100).coerceIn(TEXT_PERCENTS)
    fun iqamaOf(p: Prayer) = iqamaMinutes[p] ?: 20
    fun prayerMinutesOf(p: Prayer) = prayerMinutes[p] ?: DEFAULT_PRAYER_MINUTES

    /**
     * When the prayer starts. The seasons can carry the adhan past a fixed iqama time that nobody
     * updated; the iqama can't precede the adhan, so that day falls back to the minutes.
     */
    fun iqamaAt(p: Prayer, day: DayTimes): ZonedDateTime {
        val adhan = day.adhanOf(p)
        if (day.isFriday && p == Prayer.DHUHR) return adhan.plusMinutes(jumuahMinutes.toLong())
        val fixed = iqamaFixed[p]?.let { day.date.atTime(it).atZone(adhan.zone) }
        return if (fixed != null && fixed.isAfter(adhan)) fixed else adhan.plusMinutes(iqamaOf(p).toLong())
    }

    /** For settings that come from a file: the limits of the settings screen. */
    fun withinLimits() = copy(
        iqamaMinutes = iqamaMinutes.mapValues { it.value.coerceIn(1, 60) },
        iqamaFixed = iqamaFixed.mapValues { (p, time) -> time.coerceIn(fixedIqamaRange(p)) },
        jumuahMinutes = jumuahMinutes.coerceIn(10, 90),
        preAdhanMinutes = preAdhanMinutes.coerceIn(0, 30),
        prayerMinutes = prayerMinutes.mapValues { it.value.coerceIn(5, 60) },
        jumuahPrayerMinutes = jumuahPrayerMinutes.coerceIn(5, 60),
        postPrayerAdhkarMinutes = postPrayerAdhkarMinutes.coerceIn(0, 30),
        dayAdhkarMinutes = dayAdhkarMinutes.coerceIn(0, 60),
        adjustments = adjustments.mapValues { it.value.coerceIn(-15, 15) },
        hijriOffsetDays = hijriOffsetDays.coerceIn(-2, 2),
        eidPrayerMinutes = eidPrayerMinutes.coerceIn(0, 90),
        homeSeconds = homeSeconds.coerceIn(10, 600),
        slideSeconds = slideSeconds.coerceIn(5, 120),
        nightRestMinutes = nightRestMinutes.coerceIn(0, 240),
        morningRestMinutes = morningRestMinutes.coerceIn(0, 180),
    )

    companion object {
        const val DEFAULT_PRAYER_MINUTES = 20

        /** Every home layout still fits with all header texts at the largest size. */
        val TEXT_PERCENTS = 70..150

        /** Clock times offered for a fixed iqama: wide enough for every Saudi city in every season. */
        fun fixedIqamaRange(p: Prayer): ClosedRange<LocalTime> = when (p) {
            Prayer.FAJR -> LocalTime.of(3, 30)..LocalTime.of(7, 0)
            Prayer.DHUHR -> LocalTime.of(11, 30)..LocalTime.of(14, 30)
            Prayer.ASR -> LocalTime.of(14, 30)..LocalTime.of(17, 30)
            Prayer.MAGHRIB -> LocalTime.of(17, 0)..LocalTime.of(20, 30)
            Prayer.ISHA -> LocalTime.of(18, 30)..LocalTime.of(22, 30)
        }
    }
}
