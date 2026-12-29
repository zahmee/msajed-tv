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
- Settings: DataStore Preferences (`data/SettingsRepository.kt`)
- Owner prefers native tooling and minimal dependencies.

## Hardware facts / risks
- Dev device: Chromecast with Google TV, Android 14 (has remote, Play Store). Fine for development.
  Connected via Wireless debugging (pairing done once; the connect port changes after reboot).
- Production: Android TV box / signage player WITH an RTC battery. Without RTC + no internet,
  the clock can be wrong after a power cut → wrong prayer times. This is the #1 risk.
- No GPS on TV devices; location = choose city / enter coordinates once at setup.
- Auto-start after boot (`BootReceiver`) needs SYSTEM_ALERT_WINDOW; `install-tv.ps1` grants it via
  `appops`. Power-cycle test passed on the Chromecast (2026-11-02); repeat on the production box.

## Implemented (v0.2)
- Three persisted display styles: CLASSIC (green/gold), NIGHT (navy table), LIGHT (ivory grid).
  Settings > screens > display style includes a miniature preview. Existing installs default to CLASSIC.
- Clock trust: Android network-time cache when available; otherwise explicit date/time confirmation
  bound to BOOT_COUNT and elapsedRealtime. Conditional trust after a reboot (owner's decision,
  2026-11-02): the last trusted moment is recorded every 5 min; after a reboot the clock is accepted
  if it advanced at least this boot's uptime and at most 7 days since then (RTC kept time). A clock
  that went back, stood still, or jumped >60 s within one boot still needs confirmation; network time
  overrides all. Verified in the release build on the emulator (reboot without network time, 2026-12-29). Supported years 2026-2100. Do not weaken these checks further without asking.
- Settings writes wait for success; read/write failures have Arabic recovery messages without resetting data.
- Later pre-adhan intervals supersede long previous prayer/adhkar intervals; invalid coordinates cannot
  be silently discarded with Done. Boot permission is visible in settings and checked during installation.
- Android 12+ data extraction disabled to avoid transferring mosque/clock trust to another device.
- Debug Compose previews: app/src/debug/java/com/msajed/tv/ui/DisplayPreviews.kt.
- First-run setup / settings screen, fully remote-operable, persisted with DataStore
  (mosque name, location, iqama per prayer, Friday khutbah duration, pre-adhan,
  in-prayer duration, optional post-prayer adhkar, per-prayer minute corrections, Hijri offset, digit style)
- Location: bundled Saudi city list; "detect" button (coarse LocationManager: system last-known fix
  first — instant, a TV doesn't move — else one fused/network request capped at 15 s; fresh requests
  returned nothing on the Chromecast); manual coordinates editor applies valid input to the draft as
  it is typed (no "apply" step), empty field = keep current value (`domain/Geo.kt`: Arabic digits,
  decimal comma, both numbers in one field, swapped lat/lng auto-fixed, outside-Saudi rejected);
  custom location stores `cityName = ""` and shows the nearest city
- Settings are a draft until Save; BACK with unsaved changes opens a save / discard / keep-editing dialog
- Normal screen: clock without seconds; time to next adhan in Arabic words, whole minutes rounded up,
  seconds only in the last minute (`Formatters.remaining`). PreAdhan/Iqama countdowns keep seconds
- Phases: Normal, PreAdhan, Adhan (visual only), IqamaCountdown, Khutbah (Friday), InPrayer, AfterPrayer
- Ramadan: Isha +30 min, header greeting (follows the Hijri offset setting)
- Clock guard blocks prayer times until date/time can be trusted; see v0.2 notes above.
- Time-zone guard blocks display until the device offset matches Saudi Arabia; date settings are accessible.
- Release signing from git-ignored `keystore.properties` (see `keystore.properties.example`); unsigned without it
- Kiosk: screen kept on, BACK ignored on the display
- Remote: MENU / SETTINGS key or long-press OK → settings; BACK in settings → cancel
- Landscape only; layout designed for 960×540dp (1080p TV at xhdpi)
- 54 unit tests (clock trust, style persistence and storage failure, 312 city/month samples,
  overlap precedence, phase engine, Friday, adhkar, Ramadan + Hijri offset, adjustments, clock and zone
  guards, coordinate parsing, nearest city, remaining-time wording)

## Emulator
- AVD `MsajedTV` = system-images;android-36;google-tv;x86_64, device tv_1080p
- Start: `& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd MsajedTV`
- Preview any moment (debug builds only — shifts the app clock, not the device):
  `adb shell am start -S -n com.msajed.tv/.MainActivity --es demo_at 2026-11-06T12:15:00`
- Long-press OK: `adb shell input keyevent --longpress 23`
- adb key events come from a virtual device, so D-pad up/down only moves the cursor inside a text
  field (a real remote moves focus). Use Tab (`input keyevent 61`) to leave a text field in tests.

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
1. Review all Quran/hadith texts against a verified source; expand content
2. Ramadan taraweeh display, night dimming between Isha and Fajr, announcements area
3. Real banner/icon artwork
4. Bundled Arabic font (open license) for consistent rendering
5. Optional USB GPS receiver for offline time + location
6. Backend sync (when any connection is available, e.g. phone hotspot): content, iqama times, announcements; later central multi-mosque dashboard
7. Admin phone app configuring the screen over local network (no internet)

## Decisions from Ahmed
- Landscape screens. Adhan is visual only.

## Open questions for Ahmed
- One mosque now, or multi-mosque product with central dashboard?
- Which hardware will be bought for production?
