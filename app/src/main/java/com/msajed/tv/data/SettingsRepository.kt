package com.msajed.tv.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.Prayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "mosque_settings")

/** Persists the mosque configuration on the device; survives reboots and power cuts. */
class SettingsRepository(private val context: Context) {

    /** Emits null until the first-run setup has been saved. */
    val config: Flow<MosqueConfig?> = context.dataStore.data.map { p ->
        if (p[CONFIGURED] != true) null else p.toConfig()
    }

    suspend fun save(c: MosqueConfig) {
        context.dataStore.edit { p ->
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
        fun iqamaKey(p: Prayer) = intPreferencesKey("iqama_${p.name}")
        fun adjKey(p: Prayer) = intPreferencesKey("adj_${p.name}")
    }
}
