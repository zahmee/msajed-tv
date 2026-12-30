package com.msajed.tv.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.msajed.tv.domain.Announcement
import com.msajed.tv.domain.DateStyle
import com.msajed.tv.domain.HeaderText
import com.msajed.tv.domain.HijriMonth
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.Prayer
import com.msajed.tv.domain.DisplayStyle
import com.msajed.tv.domain.ClockAnchor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalTime

private val Context.dataStore by preferencesDataStore(name = "mosque_settings")

data class SettingsSnapshot(
    val config: MosqueConfig?,
    val clockAnchor: ClockAnchor?,
    val lastGoodClock: ClockAnchor? = null,
)

/** Persists the mosque configuration on the device; survives reboots and power cuts. */
class SettingsRepository(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.dataStore)

    val snapshot: Flow<SettingsSnapshot> = store.data.map { p ->
        SettingsSnapshot(if (p[CONFIGURED] == true) p.toConfig() else null,
            p.anchor(CLOCK_WALL, CLOCK_ELAPSED, CLOCK_BOOT),
            p.anchor(GOOD_WALL, GOOD_ELAPSED, GOOD_BOOT))
    }

    suspend fun confirmClock(anchor: ClockAnchor) {
        store.edit { p ->
            p[CLOCK_WALL] = anchor.wallMillis
            p[CLOCK_ELAPSED] = anchor.elapsedMillis
            p[CLOCK_BOOT] = anchor.bootCount
        }
    }

    /** Last moment the clock was trusted; lets an RTC box resume alone after a power cut. */
    suspend fun saveLastGoodClock(anchor: ClockAnchor) {
        store.edit { p ->
            p[GOOD_WALL] = anchor.wallMillis
            p[GOOD_ELAPSED] = anchor.elapsedMillis
            p[GOOD_BOOT] = anchor.bootCount
        }
    }

    private fun Preferences.anchor(
        wall: Preferences.Key<Long>,
        elapsed: Preferences.Key<Long>,
        boot: Preferences.Key<Int>,
    ): ClockAnchor? {
        val w = this[wall] ?: return null
        val e = this[elapsed] ?: return null
        val b = this[boot] ?: return null
        return ClockAnchor(w, e, b)
    }

    suspend fun save(c: MosqueConfig) {
        store.edit { p ->
            p[CONFIGURED] = true
            p[NAME] = c.mosqueName
            p[CITY] = c.cityName
            p[LAT] = c.latitude
            p[LNG] = c.longitude
            Prayer.entries.forEach { pr ->
                p[iqamaKey(pr)] = c.iqamaOf(pr)
                p[adjKey(pr)] = c.adjustments[pr] ?: 0
                p[prayerKey(pr)] = c.prayerMinutesOf(pr)
                val fixed = c.iqamaFixed[pr]
                if (fixed != null) p[fixedKey(pr)] = fixed.toSecondOfDay() / 60 else p.remove(fixedKey(pr))
            }
            p[JUMUAH] = c.jumuahMinutes
            p[PRE_ADHAN] = c.preAdhanMinutes
            p[JUMUAH_PRAYER] = c.jumuahPrayerMinutes
            p[ADHKAR] = c.postPrayerAdhkarMinutes
            p[DAY_ADHKAR] = c.dayAdhkarMinutes
            p[FASTING] = c.fastingReminders
            p[EID_PRAYER] = c.eidPrayerMinutes
            p[HOME_SECONDS] = c.homeSeconds
            p[SLIDE_SECONDS] = c.slideSeconds
            p[HIJRI_OFFSET] = c.hijriOffsetDays
            p[MONTH_CORRECTIONS] = c.monthCorrections.filterValues { it != 0 }
                .entries.joinToString(",") { "${it.key.key}:${it.value}" }
            p[ARABIC_DIGITS] = c.useArabicDigits
            p[DISPLAY_STYLE] = c.displayStyle.name
            p[HIJRI_STYLE] = c.hijriStyle.name
            p[GREGORIAN_STYLE] = c.gregorianStyle.name
            HeaderText.entries.forEach { p[sizeKey(it)] = c.textPercent(it) }
            p[ANNOUNCEMENTS] = c.announcements.filter { it.text.isNotBlank() }.joinToString("\n") { it.encode() }
        }
    }

    private fun Preferences.toConfig(): MosqueConfig {
        val d = MosqueConfig()
        // Up to v0.2 one duration served every prayer; it stays the value until each is set.
        val onePrayer = this[IN_PRAYER] ?: MosqueConfig.DEFAULT_PRAYER_MINUTES
        return d.copy(
            mosqueName = this[NAME] ?: d.mosqueName,
            cityName = this[CITY] ?: d.cityName,
            latitude = this[LAT] ?: d.latitude,
            longitude = this[LNG] ?: d.longitude,
            iqamaMinutes = Prayer.entries.associateWith { this[iqamaKey(it)] ?: d.iqamaOf(it) },
            adjustments = Prayer.entries.associateWith { this[adjKey(it)] ?: 0 },
            jumuahMinutes = this[JUMUAH] ?: d.jumuahMinutes,
            preAdhanMinutes = this[PRE_ADHAN] ?: d.preAdhanMinutes,
            iqamaFixed = Prayer.entries.mapNotNull { p ->
                this[fixedKey(p)]?.takeIf { it in 0 until 24 * 60 }?.let { p to LocalTime.of(it / 60, it % 60) }
            }.toMap(),
            prayerMinutes = Prayer.entries.associateWith { this[prayerKey(it)] ?: onePrayer },
            jumuahPrayerMinutes = this[JUMUAH_PRAYER] ?: onePrayer,
            postPrayerAdhkarMinutes = this[ADHKAR] ?: d.postPrayerAdhkarMinutes,
            dayAdhkarMinutes = this[DAY_ADHKAR] ?: d.dayAdhkarMinutes,
            fastingReminders = this[FASTING] ?: d.fastingReminders,
            eidPrayerMinutes = this[EID_PRAYER] ?: d.eidPrayerMinutes,
            homeSeconds = this[HOME_SECONDS] ?: d.homeSeconds,
            slideSeconds = this[SLIDE_SECONDS] ?: d.slideSeconds,
            hijriOffsetDays = this[HIJRI_OFFSET] ?: d.hijriOffsetDays,
            monthCorrections = this[MONTH_CORRECTIONS].orEmpty().split(',').mapNotNull { entry ->
                val month = HijriMonth.fromKey(entry.substringBefore(':')) ?: return@mapNotNull null
                entry.substringAfter(':', "").toIntOrNull()?.takeIf { it == 1 || it == -1 }?.let { month to it }
            }.toMap(),
            useArabicDigits = this[ARABIC_DIGITS] ?: d.useArabicDigits,
            displayStyle = DisplayStyle.entries.firstOrNull { it.name == this[DISPLAY_STYLE] }
                ?: DisplayStyle.CLASSIC,
            hijriStyle = dateStyle(HIJRI_STYLE),
            gregorianStyle = dateStyle(GREGORIAN_STYLE),
            textPercents = HeaderText.entries.associateWith { this[sizeKey(it)] ?: 100 },
            announcements = this[ANNOUNCEMENTS].orEmpty().lines().mapNotNull(Announcement::decode),
        )
    }

    private fun Preferences.dateStyle(key: Preferences.Key<String>) =
        DateStyle.entries.firstOrNull { it.name == this[key] } ?: DateStyle.NAME

    private companion object {
        val CONFIGURED = booleanPreferencesKey("configured")
        val NAME = stringPreferencesKey("mosque_name")
        val CITY = stringPreferencesKey("city")
        val LAT = doublePreferencesKey("lat")
        val LNG = doublePreferencesKey("lng")
        val JUMUAH = intPreferencesKey("jumuah_minutes")
        val PRE_ADHAN = intPreferencesKey("pre_adhan_minutes")
        val IN_PRAYER = intPreferencesKey("in_prayer_minutes")
        val JUMUAH_PRAYER = intPreferencesKey("in_prayer_JUMUAH")
        val MONTH_CORRECTIONS = stringPreferencesKey("hijri_month_corrections")
        val ADHKAR = intPreferencesKey("post_prayer_adhkar_minutes")
        val DAY_ADHKAR = intPreferencesKey("day_adhkar_minutes")
        val FASTING = booleanPreferencesKey("fasting_reminders")
        val EID_PRAYER = intPreferencesKey("eid_prayer_minutes")
        val HOME_SECONDS = intPreferencesKey("home_seconds")
        val SLIDE_SECONDS = intPreferencesKey("slide_seconds")
        val HIJRI_OFFSET = intPreferencesKey("hijri_offset_days")
        val ARABIC_DIGITS = booleanPreferencesKey("arabic_digits")
        val DISPLAY_STYLE = stringPreferencesKey("display_style")
        val HIJRI_STYLE = stringPreferencesKey("date_style_hijri")
        val GREGORIAN_STYLE = stringPreferencesKey("date_style_gregorian")
        val ANNOUNCEMENTS = stringPreferencesKey("announcements")
        val CLOCK_WALL = longPreferencesKey("clock_wall")
        val CLOCK_ELAPSED = longPreferencesKey("clock_elapsed")
        val CLOCK_BOOT = intPreferencesKey("clock_boot")
        val GOOD_WALL = longPreferencesKey("clock_good_wall")
        val GOOD_ELAPSED = longPreferencesKey("clock_good_elapsed")
        val GOOD_BOOT = intPreferencesKey("clock_good_boot")
        fun sizeKey(t: HeaderText) = intPreferencesKey("text_percent_${t.name}")
        fun iqamaKey(p: Prayer) = intPreferencesKey("iqama_${p.name}")
        fun adjKey(p: Prayer) = intPreferencesKey("adj_${p.name}")
        fun prayerKey(p: Prayer) = intPreferencesKey("in_prayer_${p.name}")
        /** Minutes after midnight; absent when the iqama follows the adhan. */
        fun fixedKey(p: Prayer) = intPreferencesKey("iqama_fixed_${p.name}")
    }
}
