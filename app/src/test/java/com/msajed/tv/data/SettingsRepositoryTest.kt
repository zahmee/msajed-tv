package com.msajed.tv.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.msajed.tv.domain.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.time.LocalTime

class SettingsRepositoryTest {
    private class MemoryStore(initial: Preferences = emptyPreferences()) : DataStore<Preferences> {
        private val state = MutableStateFlow(initial)
        var fail = false
        override val data: Flow<Preferences> get() = state
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            if (fail) throw IOException("Disk full")
            return transform(state.value).also { state.value = it }
        }
    }

    @Test fun allStylesSurviveRepositoryRecreation() = runBlocking {
        for (style in DisplayStyle.entries) {
            val store = MemoryStore()
            val cfg = MosqueConfig(mosqueName = "مسجد الاختبار", displayStyle = style, latitude = 18.3, longitude = 42.7333)
            SettingsRepository(store).save(cfg)
            val restored = SettingsRepository(store).snapshot.first().config!!
            assertEquals(style, restored.displayStyle)
            assertEquals(cfg.mosqueName, restored.mosqueName)
            assertEquals(cfg.latitude, restored.latitude, 0.0)
        }
    }

    @Test fun existingAndUnknownStylesFallBackWithoutLosingSettings() = runBlocking {
        for (style in listOf(null, "FUTURE_STYLE")) {
            val prefs = mutablePreferencesOf(booleanPreferencesKey("configured") to true,
                stringPreferencesKey("mosque_name") to "المسجد القديم")
            if (style != null) prefs[stringPreferencesKey("display_style")] = style
            val result = SettingsRepository(MemoryStore(prefs)).snapshot.first().config!!
            assertEquals(DisplayStyle.CLASSIC, result.displayStyle)
            assertEquals("المسجد القديم", result.mosqueName)
        }
    }

    @Test fun iqamaDurationAndHijriSettingsSurvive() = runBlocking {
        val store = MemoryStore()
        val cfg = MosqueConfig(
            cityName = "النرجس، الرياض",
            iqamaFixed = mapOf(Prayer.FAJR to LocalTime.of(5, 35)),
            prayerMinutes = Prayer.entries.associateWith { 10 + it.ordinal }, jumuahPrayerMinutes = 12,
            monthCorrections = mapOf(HijriMonth(1448, 9) to -1, HijriMonth(1448, 10) to 1),
        )
        SettingsRepository(store).save(cfg)
        val saved = SettingsRepository(store).snapshot.first().config!!
        assertEquals(cfg.cityName, saved.cityName)
        assertEquals(cfg.iqamaFixed, saved.iqamaFixed)
        assertEquals(cfg.prayerMinutes, saved.prayerMinutes)
        assertEquals(12, saved.jumuahPrayerMinutes)
        assertEquals(cfg.monthCorrections, saved.monthCorrections)
        // Going back to minutes after the adhan must also remove the stored clock time.
        SettingsRepository(store).save(saved.copy(iqamaFixed = emptyMap(), monthCorrections = emptyMap()))
        val cleared = SettingsRepository(store).snapshot.first().config!!
        assertTrue(cleared.iqamaFixed.isEmpty() && cleared.monthCorrections.isEmpty())
    }

    @Test fun dateStylesAndTextSizesSurvive() = runBlocking {
        val store = MemoryStore()
        val cfg = MosqueConfig(hijriStyle = DateStyle.NAME_AND_NUMBER, gregorianStyle = DateStyle.NUMBERS,
            textPercents = mapOf(HeaderText.MOSQUE to 130, HeaderText.GREGORIAN to 80))
        SettingsRepository(store).save(cfg)
        val saved = SettingsRepository(store).snapshot.first().config!!
        assertEquals(cfg.hijriStyle, saved.hijriStyle)
        assertEquals(cfg.gregorianStyle, saved.gregorianStyle)
        assertTrue(HeaderText.entries.all { cfg.textPercent(it) == saved.textPercent(it) })
        // Settings saved before these choices existed keep the look they had.
        val old = SettingsRepository(MemoryStore(mutablePreferencesOf(booleanPreferencesKey("configured") to true))).snapshot.first().config!!
        assertTrue(old.dayAdhkarMinutes == 0 && old.eidPrayerMinutes == 0 && !old.fastingReminders)
        assertTrue(old.hijriStyle == DateStyle.NAME && HeaderText.entries.all { old.textPercent(it) == 100 })
    }

    @Test fun announcementsSurviveInOrderAndEmptyOnesAreDropped() = runBlocking {
        val store = MemoryStore()
        val ads = listOf(Announcement("الأول"), Announcement("الأيام البيض", AnnouncementDays.Hijri(7, 13, 3)), Announcement("موقوف", AnnouncementDays.Off))
        SettingsRepository(store).save(MosqueConfig(announcements = ads + Announcement(" ")))
        assertEquals(ads, SettingsRepository(store).snapshot.first().config!!.announcements)
        val full = Announcement("شريحة", AnnouncementDays.Hijri(9, 1, 30), fullScreen = true)
        SettingsRepository(store).save(MosqueConfig(announcements = listOf(full), dayAdhkarMinutes = 9, fastingReminders = true,
            eidPrayerMinutes = 20, homeSeconds = 90, slideSeconds = 25))
        with(SettingsRepository(store).snapshot.first().config!!) {
            assertEquals(listOf(full), announcements)
            assertEquals(listOf(9, 20, 90, 25), listOf(dayAdhkarMinutes, eidPrayerMinutes, homeSeconds, slideSeconds))
            assertTrue(fastingReminders)
        }
        SettingsRepository(store).save(MosqueConfig())
        assertTrue(SettingsRepository(store).snapshot.first().config!!.announcements.isEmpty())
    }

    @Test fun oldSingleDurationServesEveryPrayerAfterUpdate() = runBlocking {
        val prefs = mutablePreferencesOf(booleanPreferencesKey("configured") to true,
            intPreferencesKey("in_prayer_minutes") to 33)
        val cfg = SettingsRepository(MemoryStore(prefs)).snapshot.first().config!!
        assertTrue(Prayer.entries.all { cfg.prayerMinutesOf(it) == 33 })
        assertEquals(33, cfg.jumuahPrayerMinutes)
        assertTrue(cfg.iqamaFixed.isEmpty() && cfg.monthCorrections.isEmpty())
    }

    @Test fun failedSaveDoesNotReplacePreviousSettings() = runBlocking {
        val store = MemoryStore()
        val repo = SettingsRepository(store)
        repo.save(MosqueConfig(displayStyle = DisplayStyle.NIGHT))
        store.fail = true
        try {
            repo.save(MosqueConfig(displayStyle = DisplayStyle.LIGHT))
            fail("Expected storage failure")
        } catch (_: IOException) { }
        assertEquals(DisplayStyle.NIGHT, repo.snapshot.first().config!!.displayStyle)
    }

    @Test fun confirmingClockPreservesMosqueAndStyle() = runBlocking {
        val store = MemoryStore()
        val repo = SettingsRepository(store)
        repo.save(MosqueConfig(displayStyle = DisplayStyle.LIGHT))
        val anchor = ClockAnchor(1_800_000_000_000, 12345, 10)
        repo.confirmClock(anchor)
        assertEquals(anchor, SettingsRepository(store).snapshot.first().clockAnchor)
        assertEquals(DisplayStyle.LIGHT, repo.snapshot.first().config!!.displayStyle)
    }

    @Test fun lastGoodClockIsStoredSeparatelyFromConfirmation() = runBlocking {
        val store = MemoryStore()
        val repo = SettingsRepository(store)
        val confirmation = ClockAnchor(1_800_000_000_000, 12345, 10)
        val lastGood = ClockAnchor(1_800_000_300_000, 312345, 10)
        repo.confirmClock(confirmation)
        repo.saveLastGoodClock(lastGood)
        val snapshot = SettingsRepository(store).snapshot.first()
        assertEquals(confirmation, snapshot.clockAnchor)
        assertEquals(lastGood, snapshot.lastGoodClock)
    }

    private val everything = MosqueConfig(
        mosqueName = "جامع = \\ الهدى\\n", cityName = "النرجس، الرياض", latitude = 24.8231, longitude = 46.6652,
        iqamaMinutes = Prayer.entries.associateWith { 11 + it.ordinal }, iqamaFixed = mapOf(Prayer.FAJR to LocalTime.of(5, 35)),
        jumuahMinutes = 41, preAdhanMinutes = 7, prayerMinutes = Prayer.entries.associateWith { 12 + it.ordinal }, jumuahPrayerMinutes = 13,
        postPrayerAdhkarMinutes = 6, dayAdhkarMinutes = 10, adjustments = Prayer.entries.associateWith { it.ordinal - 2 }, hijriOffsetDays = -1,
        monthCorrections = mapOf(HijriMonth(1448, 9) to -1), useArabicDigits = false, displayStyle = DisplayStyle.RIWAQ,
        hijriStyle = DateStyle.NUMBERS, gregorianStyle = DateStyle.NAME_AND_NUMBER, textPercents = HeaderText.entries.associateWith { 80 + 10 * it.ordinal },
        announcements = listOf(Announcement("درس | بعد العصر"), Announcement("شريحة", AnnouncementDays.Hijri(9, 1, 30), fullScreen = true)),
        fastingReminders = true, eidPrayerMinutes = 20, homeSeconds = 90, slideSeconds = 25,
        extraTimes = true, nightRestMinutes = 120, morningRestMinutes = 45, phoneChime = true,
        restShowsNext = false, restShowsDate = false, approachBar = false, pixelShift = false,
    )

    @Test fun everySettingSurvivesStorageAndTheWayToAnotherDevice() = runBlocking {
        val store = MemoryStore()
        SettingsRepository(store).save(everything)
        assertEquals(everything, SettingsRepository(store).snapshot.first().config)
        assertEquals(everything, SettingsRepository.decode(SettingsRepository.encode(everything)))
        assertFalse(SettingsRepository.encode(everything).contains("clock"))
        assertEquals(MosqueConfig().displayStyle, SettingsRepository.decode(SettingsRepository.encode(MosqueConfig()))!!.displayStyle)
    }

    @Test fun aDisplayIsNotTakenForAPhoneAndAPhoneStaysOne() = runBlocking {
        val store = MemoryStore()
        SettingsRepository(store).save(MosqueConfig())
        assertFalse(SettingsRepository(store).snapshot.first().phone)
        SettingsRepository(store).save(MosqueConfig(), fromPhone = true)
        SettingsRepository(store).save(everything)
        assertTrue(SettingsRepository(store).snapshot.first().phone)
        assertFalse("it does not travel to a TV", SettingsRepository.encode(everything).contains("phone_screens"))
    }

    @Test fun strangeTextIsRefusedAndWildNumbersAreLimited() {
        val text = SettingsRepository.encode(everything)
        assertNull(SettingsRepository.decode(""))
        assertNull(SettingsRepository.decode("hello"))
        assertNull(SettingsRepository.decode("bconfigured=false"))
        assertNull(SettingsRepository.decode(text.replace("dlat=24.8231", "dlat=NaN")))
        assertNull(SettingsRepository.decode(text.replace("dlat=24.8231", "dlat=51.5")))
        assertNull(SettingsRepository.decode(text.replace("ihome_seconds=90", "shome_seconds=90")))
        val wild = SettingsRepository.decode(text.replace("ihome_seconds=90", "ihome_seconds=-5").replace("iiqama_ASR=13", "iiqama_ASR=9999") + "\nifrom_the_future=3")!!
        assertEquals(10, wild.homeSeconds)
        assertEquals(60, wild.iqamaOf(Prayer.ASR))
        // The limits must not change anything that the settings screen itself allows.
        assertEquals(everything, everything.withinLimits())
        assertEquals(MosqueConfig(), MosqueConfig().withinLimits())
    }
}
