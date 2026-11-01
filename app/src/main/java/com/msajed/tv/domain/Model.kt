package com.msajed.tv.domain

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
    fun adhanOf(p: Prayer): ZonedDateTime = when (p) {
        Prayer.FAJR -> fajr
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
    }
}

/**
 * Per-mosque settings. Stored on the device (DataStore) — later synced from the backend.
 * Defaults are placeholders for development (Jeddah).
 */
data class MosqueConfig(
    val mosqueName: String = "مسجد",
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
    /** Show supplications this many minutes before adhan. */
    val preAdhanMinutes: Int = 5,
    /** How long the "adhan now" screen stays up. Must be shorter than every iqama interval. */
    val adhanDisplayMinutes: Int = 3,
    /** Clock-only screen duration after iqama. */
    val inPrayerMinutes: Int = 20,
    /** Extra minutes added to Isha during Ramadan (Umm al-Qura: 90 → 120). */
    val ramadanIshaExtraMinutes: Int = 30,
    /** Manual per-prayer corrections in minutes (official tables sometimes differ by 1–2 min). */
    val adjustments: Map<Prayer, Int> = emptyMap(),
    val useArabicDigits: Boolean = true,
)
