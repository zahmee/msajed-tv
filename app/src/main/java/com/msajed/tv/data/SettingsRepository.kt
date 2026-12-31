package com.msajed.tv.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.msajed.tv.domain.Announcement
import com.msajed.tv.domain.DateStyle
import com.msajed.tv.domain.Geo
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
    /** Set up on the phone screens. A touch panel set up as a display before there were any stays a display. */
    val phone: Boolean = false,
)

/** Persists the mosque configuration on the device; survives reboots and power cuts. */
class SettingsRepository(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.dataStore)

    val snapshot: Flow<SettingsSnapshot> = store.data.map { p ->
        SettingsSnapshot(if (p[CONFIGURED] == true) p.toConfig() else null,
            p.anchor(CLOCK_WALL, CLOCK_ELAPSED, CLOCK_BOOT),
            p.anchor(GOOD_WALL, GOOD_ELAPSED, GOOD_BOOT),
            phone = p[PHONE] == true)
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

    suspend fun save(c: MosqueConfig, fromPhone: Boolean = false) {
        store.edit {
            it.put(c)
            if (fromPhone) it[PHONE] = true
        }
    }

    companion object {
        /** The settings as text, for another device. Nothing about this device's clock is in it. */
        fun encode(c: MosqueConfig): String = mutablePreferencesOf().apply { put(c) }.asMap().entries.joinToString("\n") { (key, value) ->
            val type = when (value) { is Boolean -> 'b'; is Int -> 'i'; is Double -> 'd'; else -> 's' }
            "$type${key.name}=" + value.toString().replace("\\", "\\\\").replace("\n", "\\n")
        }

        /** Null when the text is not from [encode]. Settings of a newer version that this one does not know are left out. */
        fun decode(text: String): MosqueConfig? {
            val p = mutablePreferencesOf()
            for (line in text.split('\n')) {
                val name = line.drop(1).substringBefore('=')
                val value = line.substringAfter('=')
                when (line.firstOrNull()) {
                    'b' -> p[booleanPreferencesKey(name)] = value.toBoolean()
                    'i' -> p[intPreferencesKey(name)] = value.toIntOrNull() ?: return null
                    'd' -> p[doublePreferencesKey(name)] = value.toDoubleOrNull() ?: return null
                    's' -> p[stringPreferencesKey(name)] = Regex("""\\(.)""").replace(value) { if (it.groupValues[1] == "n") "\n" else it.groupValues[1] }
                    else -> return null
                }
            }
            return try {
                if (p[CONFIGURED] == true) p.toConfig().takeIf { Geo.isInSaudi(it.latitude, it.longitude) }?.withinLimits() else null
            } catch (_: ClassCastException) { // a known name with another type
                null
            }
        }

        private fun MutablePreferences.put(c: MosqueConfig) {
            this[CONFIGURED] = true
            this[NAME] = c.mosqueName
            this[CITY] = c.cityName
            this[LAT] = c.latitude
            this[LNG] = c.longitude
            Prayer.entries.forEach { pr ->
                this[iqamaKey(pr)] = c.iqamaOf(pr)
                this[adjKey(pr)] = c.adjustments[pr] ?: 0
                this[prayerKey(pr)] = c.prayerMinutesOf(pr)
                val fixed = c.iqamaFixed[pr]
                if (fixed != null) this[fixedKey(pr)] = fixed.toSecondOfDay() / 60 else remove(fixedKey(pr))
            }
            this[JUMUAH] = c.jumuahMinutes
            this[PRE_ADHAN] = c.preAdhanMinutes
            this[JUMUAH_PRAYER] = c.jumuahPrayerMinutes
            this[ADHKAR] = c.postPrayerAdhkarMinutes
            this[DAY_ADHKAR] = c.dayAdhkarMinutes
            this[FASTING] = c.fastingReminders
            this[EID_PRAYER] = c.eidPrayerMinutes
            this[HOME_SECONDS] = c.homeSeconds
            this[SLIDE_SECONDS] = c.slideSeconds
            this[EXTRA_TIMES] = c.extraTimes
            this[NIGHT_REST] = c.nightRestMinutes
            this[MORNING_REST] = c.morningRestMinutes
            this[REST_NEXT] = c.restShowsNext
            this[REST_DATE] = c.restShowsDate
            this[PHONE_CHIME] = c.phoneChime
            this[APPROACH_BAR] = c.approachBar
            this[PIXEL_SHIFT] = c.pixelShift
            this[HIJRI_OFFSET] = c.hijriOffsetDays
            this[MONTH_CORRECTIONS] = c.monthCorrections.filterValues { it != 0 }
                .entries.joinToString(",") { "${it.key.key}:${it.value}" }
            this[ARABIC_DIGITS] = c.useArabicDigits
            this[DISPLAY_STYLE] = c.displayStyle.name
            this[HIJRI_STYLE] = c.hijriStyle.name
            this[GREGORIAN_STYLE] = c.gregorianStyle.name
            HeaderText.entries.forEach { this[sizeKey(it)] = c.textPercent(it) }
            this[ANNOUNCEMENTS] = c.announcements.filter { it.text.isNotBlank() }.joinToString("\n") { it.encode() }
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
                extraTimes = this[EXTRA_TIMES] ?: d.extraTimes,
                nightRestMinutes = this[NIGHT_REST] ?: d.nightRestMinutes,
                morningRestMinutes = this[MORNING_REST] ?: d.morningRestMinutes,
                restShowsNext = this[REST_NEXT] ?: d.restShowsNext,
                restShowsDate = this[REST_DATE] ?: d.restShowsDate,
                phoneChime = this[PHONE_CHIME] ?: d.phoneChime,
                approachBar = this[APPROACH_BAR] ?: d.approachBar,
                pixelShift = this[PIXEL_SHIFT] ?: d.pixelShift,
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

        private val CONFIGURED = booleanPreferencesKey("configured")
        /** About this device, so it is not in [put]: it never travels to another one. */
        private val PHONE = booleanPreferencesKey("phone_screens")
        private val NAME = stringPreferencesKey("mosque_name")
        private val CITY = stringPreferencesKey("city")
        private val LAT = doublePreferencesKey("lat")
        private val LNG = doublePreferencesKey("lng")
        private val JUMUAH = intPreferencesKey("jumuah_minutes")
        private val PRE_ADHAN = intPreferencesKey("pre_adhan_minutes")
        private val IN_PRAYER = intPreferencesKey("in_prayer_minutes")
        private val JUMUAH_PRAYER = intPreferencesKey("in_prayer_JUMUAH")
        private val MONTH_CORRECTIONS = stringPreferencesKey("hijri_month_corrections")
        private val ADHKAR = intPreferencesKey("post_prayer_adhkar_minutes")
        private val DAY_ADHKAR = intPreferencesKey("day_adhkar_minutes")
        private val FASTING = booleanPreferencesKey("fasting_reminders")
        private val EID_PRAYER = intPreferencesKey("eid_prayer_minutes")
        private val HOME_SECONDS = intPreferencesKey("home_seconds")
        private val SLIDE_SECONDS = intPreferencesKey("slide_seconds")
        private val EXTRA_TIMES = booleanPreferencesKey("extra_times")
        private val NIGHT_REST = intPreferencesKey("night_rest_minutes")
        private val MORNING_REST = intPreferencesKey("morning_rest_minutes")
        private val REST_NEXT = booleanPreferencesKey("rest_shows_next")
        private val REST_DATE = booleanPreferencesKey("rest_shows_date")
        private val PHONE_CHIME = booleanPreferencesKey("phone_chime")
        private val APPROACH_BAR = booleanPreferencesKey("approach_bar")
        private val PIXEL_SHIFT = booleanPreferencesKey("pixel_shift")
        private val HIJRI_OFFSET = intPreferencesKey("hijri_offset_days")
        private val ARABIC_DIGITS = booleanPreferencesKey("arabic_digits")
        private val DISPLAY_STYLE = stringPreferencesKey("display_style")
        private val HIJRI_STYLE = stringPreferencesKey("date_style_hijri")
        private val GREGORIAN_STYLE = stringPreferencesKey("date_style_gregorian")
        private val ANNOUNCEMENTS = stringPreferencesKey("announcements")
        private val CLOCK_WALL = longPreferencesKey("clock_wall")
        private val CLOCK_ELAPSED = longPreferencesKey("clock_elapsed")
        private val CLOCK_BOOT = intPreferencesKey("clock_boot")
        private val GOOD_WALL = longPreferencesKey("clock_good_wall")
        private val GOOD_ELAPSED = longPreferencesKey("clock_good_elapsed")
        private val GOOD_BOOT = intPreferencesKey("clock_good_boot")
        private fun sizeKey(t: HeaderText) = intPreferencesKey("text_percent_${t.name}")
        private fun iqamaKey(p: Prayer) = intPreferencesKey("iqama_${p.name}")
        private fun adjKey(p: Prayer) = intPreferencesKey("adj_${p.name}")
        private fun prayerKey(p: Prayer) = intPreferencesKey("in_prayer_${p.name}")
        /** Minutes after midnight; absent when the iqama follows the adhan. */
        private fun fixedKey(p: Prayer) = intPreferencesKey("iqama_fixed_${p.name}")
    }
}
