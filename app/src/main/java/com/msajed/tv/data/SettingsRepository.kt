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
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.Prayer
import com.msajed.tv.domain.DisplayStyle
import com.msajed.tv.domain.ClockAnchor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
            }
            p[JUMUAH] = c.jumuahMinutes
            p[PRE_ADHAN] = c.preAdhanMinutes
            p[IN_PRAYER] = c.inPrayerMinutes
            p[ADHKAR] = c.postPrayerAdhkarMinutes
            p[HIJRI_OFFSET] = c.hijriOffsetDays
            p[ARABIC_DIGITS] = c.useArabicDigits
            p[DISPLAY_STYLE] = c.displayStyle.name
        }
    }

    private fun Preferences.toConfig(): MosqueConfig {
        val d = MosqueConfig()
        return d.copy(
            mosqueName = this[NAME] ?: d.mosqueName,
            cityName = this[CITY] ?: d.cityName,
            latitude = this[LAT] ?: d.latitude,
            longitude = this[LNG] ?: d.longitude,
            iqamaMinutes = Prayer.entries.associateWith { this[iqamaKey(it)] ?: d.iqamaOf(it) },
            adjustments = Prayer.entries.associateWith { this[adjKey(it)] ?: 0 },
            jumuahMinutes = this[JUMUAH] ?: d.jumuahMinutes,
            preAdhanMinutes = this[PRE_ADHAN] ?: d.preAdhanMinutes,
            inPrayerMinutes = this[IN_PRAYER] ?: d.inPrayerMinutes,
            postPrayerAdhkarMinutes = this[ADHKAR] ?: d.postPrayerAdhkarMinutes,
            hijriOffsetDays = this[HIJRI_OFFSET] ?: d.hijriOffsetDays,
            useArabicDigits = this[ARABIC_DIGITS] ?: d.useArabicDigits,
            displayStyle = DisplayStyle.entries.firstOrNull { it.name == this[DISPLAY_STYLE] }
                ?: DisplayStyle.CLASSIC,
        )
    }

    private companion object {
        val CONFIGURED = booleanPreferencesKey("configured")
        val NAME = stringPreferencesKey("mosque_name")
        val CITY = stringPreferencesKey("city")
        val LAT = doublePreferencesKey("lat")
        val LNG = doublePreferencesKey("lng")
        val JUMUAH = intPreferencesKey("jumuah_minutes")
        val PRE_ADHAN = intPreferencesKey("pre_adhan_minutes")
        val IN_PRAYER = intPreferencesKey("in_prayer_minutes")
        val ADHKAR = intPreferencesKey("post_prayer_adhkar_minutes")
        val HIJRI_OFFSET = intPreferencesKey("hijri_offset_days")
        val ARABIC_DIGITS = booleanPreferencesKey("arabic_digits")
        val DISPLAY_STYLE = stringPreferencesKey("display_style")
        val CLOCK_WALL = longPreferencesKey("clock_wall")
        val CLOCK_ELAPSED = longPreferencesKey("clock_elapsed")
        val CLOCK_BOOT = intPreferencesKey("clock_boot")
        val GOOD_WALL = longPreferencesKey("clock_good_wall")
        val GOOD_ELAPSED = longPreferencesKey("clock_good_elapsed")
        val GOOD_BOOT = intPreferencesKey("clock_good_boot")
        fun iqamaKey(p: Prayer) = intPreferencesKey("iqama_${p.name}")
        fun adjKey(p: Prayer) = intPreferencesKey("adj_${p.name}")
    }
}
