# Msajed — Mosque prayer-times display for Android TV / Google TV

## Communicating with the owner (Ahmed)
- Reply in Arabic.
- Put every English word/term on its own separate line; keep Arabic sentences pure Arabic
  (mixed Arabic/English on one line breaks text direction for him).
- Be logical and realistic; use current (2026) practices only. Ask when the picture is unclear.

## Goal
A full-screen app for mosque TV screens. Most mosques have NO internet → must work fully offline.
Saudi Arabia, Umm al-Qura calculation method.

## Screen flow (state machine — `domain/ScreenPhase.kt`, `PhaseEngine`)
1. Normal: big clock, Hijri + Gregorian date, mosque name, 5 prayers + sunrise (adhan + iqama), countdown to next adhan.
2. PreAdhan: N minutes before adhan → supplications + countdown.
3. Adhan: "adhan now" screen. VISUAL ONLY by default — in Saudi the muezzin calls live.
4. IqamaCountdown: countdown to iqama + rotating verses / duas.
5. InPrayer: from iqama, hide everything, only a large dim clock.
6. 20 min after iqama → back to Normal.
PhaseEngine is pure Kotlin (java.time only) and unit-tested — keep it that way.

## Stack (decided)
- Kotlin, AGP 9.4.1 (built-in Kotlin, no kotlin-android plugin), Compose compiler plugin 2.3.21
- Gradle 9.7.1, JDK 21, compileSdk/targetSdk 37, minSdk 26
- UI: Compose for TV `androidx.tv:tv-material:1.1.0` — do NOT add `androidx.compose.material3` (mixing causes odd behaviour)
- Prayer times: `com.batoulapps.adhan:adhan2:0.0.7`, `CalculationMethod.UMM_AL_QURA` (Fajr 18.5°, Isha = Maghrib + 90 min; +30 min in Ramadan)
- Hijri date + Ramadan detection: `java.time.chrono.HijrahDate` (Umm al-Qura based, no extra lib)
- Settings: DataStore (dependency added, not wired yet)
- Owner prefers native tooling and minimal dependencies.

## Hardware facts / risks
- Dev device: Chromecast with Google TV (has remote, Play Store). Fine for development.
- Production: Android TV box / signage player WITH an RTC battery. Without RTC + no internet,
  the clock can be wrong after a power cut → wrong prayer times. This is the #1 risk.
- No GPS on TV devices; location = choose city / enter coordinates once at setup.
- Google TV may block auto-start after boot (`BootReceiver`) — verify on real hardware.

## Commands (PowerShell, from D:\msajed)
- Build + tests: `.\gradlew.bat testDebugUnitTest assembleDebug`
- Connect TV: `.\scripts\connect-tv.ps1 -Ip 192.168.x.x -Port 5555`
- Install + launch: `.\scripts\install-tv.ps1`
- adb lives at `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe` (not on PATH — see scripts/setup-env.ps1)

## Layout
- `domain/` pure logic: Model, PrayerCalculator, ScreenPhase/PhaseEngine
- `ui/` Compose for TV screens + Formatters (Arabic-Indic digits optional)
- `data/Content.kt` rotating texts — every verse/hadith MUST be verified against a trusted source
- `MainActivity` keeps screen on, RTL, 1-second ticker

## Roadmap (next steps)
1. First-run setup screen (remote-friendly): mosque name, city list (bundled offline) or coordinates, iqama minutes per prayer → DataStore
2. Clock-sanity guard: if system time is implausible, show "set the time" instead of wrong times
3. Friday mode (khutbah), Ramadan mode (taraweeh), post-prayer adhkar, night screen-off between Isha and Fajr
4. Bundled Arabic font (open license) for consistent rendering
5. Optional USB GPS receiver for offline time + location
6. Backend sync (when any connection is available, e.g. phone hotspot): content, iqama times, announcements; later central multi-mosque dashboard
7. Admin phone app configuring the screen over local network (no internet)

## Open questions for Ahmed
- Landscape or portrait screens?
- Adhan audio or visual only? (default: visual only)
- One mosque now, or multi-mosque product with central dashboard?
- Which hardware will be bought for production?
