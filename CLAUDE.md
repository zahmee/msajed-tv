# Msajed — Mosque prayer-times display for Android TV / Google TV, with phone screens

## Communicating with the owner (Ahmed)
- Reply in Arabic.
- Put every English word/term on its own separate line; keep Arabic sentences pure Arabic
  (mixed Arabic/English on one line breaks text direction for him).
- Be logical and realistic; use current (2026) practices only. Ask when the picture is unclear.

## Repository
- PUBLIC on GitHub since 2026-12-30: https://github.com/zahmee/msajed-tv (branch `main`), free and open source, code under MIT.
  Everything committed is visible to everyone: no keys, addresses, real mosque settings or private notes.
- `README.md` is the public description (Arabic first, then English; pictures in `docs/images/`). Keep it true when features change.

## Releases (owner's standing instruction, 2026-12-30)
- When a version upgrade is finished, publish it as a new GitHub release so people can update. Steps: `docs/releasing.md`.
  Raise versionCode and versionName, set RELEASE_DATE, write `docs/releases/<version>.md` (first line = title), update README and
  `docs/install.md` if something changed, run `.\scripts\release.ps1` (tests, signed build, checks), install that APK over the
  previous release on the emulator and see that the settings stay, commit and push main, then `.\scripts\release.ps1 -Publish`.
- Never change the applicationId, the signing key or the asset name `Msajed-TV.apk`, and never replace a published file:
  users update by installing over the old version from one fixed link.
- The app has no INTERNET permission and promises so in the README; the script refuses to publish an APK that asks for it.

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

## Implemented (v0.10.0, versionCode 12)
- Phone and tablet screens (0.10.0): `ui/phone/`, one app and one APK. `data/DeviceKind.kt` decides: not a television, and a finger touchscreen
  (or a computer). `MainActivity.App` opens `PhoneApp` when there is no config yet or the config was saved by the phone screens (`phone_screens`
  key, `SettingsSnapshot.phone`); a touch panel already set up as a display stays one, and the
  first phone page can turn a new one into a display ("جهاز معلّق في مسجد؟"). That key is not a setting: never put it in `put`/`encode`.
  Tabs: times (`domain/NextEvent.kt` = next adhan or iqama), adhkar (same `Content`), settings (saved at once, no Save button). "عرض شاشة المسجد"
  shows the real display letterboxed at 960x540dp in landscape. Only foundation and tv-material `Text`: material3 stays out.
  Phone screens only show a notice for a foreign time zone or a clock that disagrees with the network; the display keeps its full guards.
  No notifications, no adhan sound, no pictures, no link between phone and TV. The TV was compared picture by picture with 0.9.0: identical
- Adaptive launcher icon with a mosque clock and a matching Arabic TV banner.
- Eight persisted home layouts: CLASSIC (green/gold mihrab), NIGHT (navy table), LIGHT (ivory grid), RIWAQ (sandstone prayer arcade), ZELLIJ (teal tile clock and prayer ledger),
  RIWAQ_CRESCENT, RIWAQ_MINARET and RIWAQ_LANTERN (night arcades with illustrated centres).
  Settings > look > display style previews the actual layout. Existing saved choices are retained, with CLASSIC as the fallback.
- Tester builds: `dist/` (git-ignored) holds the signed release APK and its Arabic instructions, `Msajed-TV-<version>.apk`.
  Upgrading from 0.2.0 keeps the settings (tested on the emulator). The Chromecast runs the Google Play build since
  2026-12-31 (internal test, our release key): signed APKs from `dist/` install over it, but `install-tv.ps1` (debug key) does not until the app
  is removed, which erases its settings. Save them first (settings > system). Raise versionCode and versionName for every tester build.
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
- Settings are tabs (`SettingsTab` in `ui/SettingsScreen.kt`): mosque, iqama, screens, look, date, text, times, system. A tab
  opens on focus; BACK inside a tab returns to the tabs, BACK on the tabs leaves; Save/Cancel stay at the bottom. Wrong
  coordinates stay as typed in their tab and block saving
- Header (`DisplayHeader`): the day name stands beside both dates. Hijri and Gregorian each have a `DateStyle` (month name /
  numbers only / name and number), and `HeaderText` sizes (mosque, city, day, Hijri, Gregorian) go from 70 to 150%, with a live
  preview in the date and text tabs. In CLASSIC the clock shrinks when a larger header leaves it less height
- Announcements (0.4.0): `domain/Announcement.kt` (daily / one weekday / Hijri date + length every year / off), saved one per line under
  the key `announcements`; days it cannot read are kept as "off". Tab `ui/AnnouncementSettings.kt`; bar `ui/AnnouncementBar.kt` on the
  normal and iqama screens only, never in prayer. `WithBars` scales the screen above it by density, so layouts need no change
- After-prayer adhkar (0.4.0): the full set of 8, `Content.afterPrayer(prayer)`: extra texts after Fajr and Maghrib. Each text has its own
  seconds; `Content.afterPrayerMinutes` (6) is what the setting jumps to when turned on. Still off by default
- 0.5.0, all off by default: `ScreenPhase.DayAdhkar` (morning after Fajr, evening after Asr, once the after-prayer screen ends;
  `Content.dayAdhkar(morning)`); `domain/Reminders.kt` puts fasting reminders (from Asr of the day before) and the Eid prayer time in
  the bar, and never says "tomorrow" on 29 Ramadan; `Announcement.fullScreen` (`;FULL` in the saved line) and the pictures of
  `data/SlidePictures.kt` take turns with the home screen (`ui/Slides.kt`). Pictures are copied from any folder named `Msajed`
  (device or USB, through MediaStore; TVs have no file picker) into `filesDir/slides`; checked with a virtual USB disk on the emulator
- 0.6.0: `ScreenPhase.Rest` (dark screen with a small moving clock, N minutes after the adhan of Isha and after sunrise, until an hour
  before the next adhan; never on Friday or Eid mornings; off by default). Iqama countdown red in the last 90 s (`Alert`), optional
  sound at 60 s (`ui/Chime.kt`, computed, no file). `Reminder.Duha` / `Reminder.Night` in the bar (off by default)
- 0.8.0: `ui/ScreenBars.kt` and `domain/Approach.kt`: bar under everything on the home and pre-adhan screens, fills from the last adhan to the
  next; its colour follows the minutes left (blue until 60, red from 10), never the length. `domain/ScreenCare.kt`: `shift` moves the
  picture by up to 4 dp, one step every 3 min (`Modifier.drift()`; full-width backgrounds that drift need `bleed`), and `spots` puts the
  clock, next adhan and date of the dark screen in another row every 2 min. Four settings: `approachBar`, `pixelShift` (tab look),
  `restShowsNext`, `restShowsDate` (tab screens), all on by default at the owner's wish; the dark screen itself stays off
- Font: Noto Naskh Arabic bundled in `res/font`, applied by `AppTheme`; `BasicText` and `BasicTextField` need `AppFont` explicitly.
  A `Text` with its own style must start from `LocalTextStyle.current`. The look equals the emulator's system font, so layouts did not move
- Settings transfer (`data/SettingsTransfer.kt`, settings > system): `SettingsRepository.encode/decode` inside a private PNG chunk
  (`domain/SettingsPicture.kt`), in `Pictures/Msajed` of the USB stick or else of the device. A picture because apps may not read other
  files of a stick and TVs have no file picker. Restoring only fills the draft; the user presses Save. The clock keys never travel.
  A new setting must be added to `put`, `toConfig`, `withinLimits` and the `everything` test. Saving needs API 29
- Home screen mode (`data/HomeScreen.kt`): activity-alias `HomeScreenActivity`, disabled until chosen. Google TV refuses (its launcher
  has priority > 0; `isLocked` says so at once). Checked on the emulator with the Google launcher disabled: HOME and a reboot open the app
- Weak or disputed adhkar are left out on purpose; the list with reasons is in `docs/texts-review.md`. Don't add them without asking
- Texts: every one compared with its source on 2026-12-30, `docs/texts-review.md` (not a scholar's approval; don't claim it is)
- About page (`ui/AboutScreen.kt`, 0.6.1): last row of settings > system. Version, `BuildConfig.RELEASE_DATE` (set in
  `app/build.gradle.kts`; `release.ps1` insists on today's date), start of the project, update address, and the developer CDIT with its
  contact details, the same as the About page of the phone app. Text under the last focusable row of a tab can't be reached with a
  remote (0.6.0 hid the version that way): put such things in a row that takes the focus
- Places (phase 1 of the backlog, 2026-12-30): `assets/places_sa.tsv`, 4,049 Saudi places (149 governorate seats, 94 towns,
  3,311 villages, 495 districts), generated by `tools/build_places.py` from `tools/places_main.tsv` (checked by hand, wins
  conflicts; the 26 cities of v0.2 keep their exact coordinates) + the phone app's `places_ar.tsv` + `tools/places_centres.tsv`
  (574 centres and villages the phone list lacks or puts in another region; its header explains the sources). Never edit the asset by hand.
  Of 1,366 official centres in Arabic Wikipedia's list 865 are now in ours (18 under another spelling); `docs/places-missing.md`
  names the other 501. GeoNames' full Saudi file (2026-12-30) was searched too; it has no confirmed position for them.
  Picker (`ui/PlacePicker.kt`): region → cities / districts / villages, plus search over the whole list. GeoNames is CC BY 4.0 and
  OpenStreetMap ODbL: keep the credit line in the picker and `THIRD_PARTY_NOTICES.md`.
- Naming a position (`Places.nameAt`): typed coordinates may give «الحي، المدينة»; a detected (coarse) fix names the town only.
  The name on the display (`cityName`) can be edited by hand; changing the coordinates renames it
- Iqama per prayer: minutes after the adhan or a fixed clock time (OK toggles). `MosqueConfig.iqamaAt` is the only place that
  computes it; a fixed time not after that day's adhan falls back to the minutes. Friday always uses the khutbah duration
- Prayer-screen duration per prayer, and separately for Jumuah (the old single value is the fallback for saved settings)
- Hijri date: `domain/HijriCalendar.kt`; general offset + the start of the current or next month moved a day for an announced
  sighting. Months keep 29–30 days: if needed the following month moves too. Ramadan (Isha +30) follows it
- Location: "detect" button (coarse LocationManager: system last-known fix
  first — instant, a TV doesn't move — else one fused/network request capped at 15 s; fresh requests
  returned nothing on the Chromecast); manual coordinates editor applies valid input to the draft as
  it is typed (no "apply" step), empty field = keep current value (`domain/Geo.kt`: Arabic digits,
  decimal comma, both numbers in one field, swapped lat/lng auto-fixed, outside-Saudi rejected);
  the nearest main place and its distance are shown under the location rows
- Settings are a draft until Save; BACK with unsaved changes opens a save / discard / keep-editing dialog
- Normal screen: clock without seconds; time to next adhan in Arabic words, whole minutes rounded up,
  seconds only in the last minute (`Formatters.remaining`). PreAdhan/Iqama countdowns keep seconds
- Phases: Normal, PreAdhan, Adhan (visual only), IqamaCountdown, Khutbah (Friday), InPrayer, AfterPrayer
- Ramadan: Isha +30 min, header greeting (follows the Hijri offset setting)
- Clock guard blocks prayer times until date/time can be trusted; see v0.2 notes above.
- Time-zone guard blocks display until the device offset matches Saudi Arabia; date settings are accessible.
- Release signing from git-ignored `keystore.properties` (see `keystore.properties.example`); unsigned without it
- Kiosk: screen kept on once the mosque is set up (not on the first-run page). BACK shows a hint and leaves on a second press within 4 s,
  because Google Play requires BACK to reach the home screen; ignored only while the app is the home screen (0.9.0)
- `BootReceiver` also runs on MY_PACKAGE_REPLACED: the display returns after an update (needs the same overlay permission)
- Google Play (0.9.0, prepared 2026-12-31): `docs/play-store.md` has the answers, the reviewer notes and the signing-key steps; listing texts and pictures in
  `app/src/main/play` (layout of the triplet publisher plugin, which is not added). One build serves GitHub and the store: same applicationId and
  same key, so the store must be given our key before its first release. `PrivacyScreen` (in `AboutScreen.kt`) and `PRIVACY_POLICY.md` go together.
  The Android 16 photo picker opens on TV but the D-pad can't reach its pictures, so READ_MEDIA_IMAGES stays, with a declaration
- Remote: MENU / SETTINGS key or long-press OK → settings; BACK in settings → cancel
- The display is landscape only (set in code, not in the manifest, since phones turn); layout designed for 960×540dp (1080p TV at xhdpi)
- 119 unit tests (device kind, next adhan or iqama, clock trust, announcements, reminders, settings transfer, displayed texts, settings persistence and storage failure, places list, Hijri corrections, all main places × 12 months,
  overlap precedence, phase engine, Friday, adhkar, Ramadan + Hijri offset, adjustments, clock and zone
  guards, coordinate parsing, remaining-time wording)

## Emulator
- AVD `MsajedTV` = system-images;android-36;google-tv;x86_64, device tv_1080p
- Start: `& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd MsajedTV`
- Preview any moment (debug builds only — shifts the app clock, not the device):
  `adb shell am start -S -n com.msajed.tv/.MainActivity --es demo_at 2026-11-06T12:15:00`
- Phone AVD `MsajedPhone` = system-images;android-35;google_apis_playstore;x86_64, pixel_7. Turn it with `adb shell wm user-rotation lock 0|1`
- Long-press OK: `adb shell input keyevent --longpress 23`
- adb key events come from a virtual device, so D-pad up/down only moves the cursor inside a text
  field (a real remote moves focus). Use Tab (`input keyevent 61`) to leave a text field in tests.

## Commands (PowerShell, from D:\msajed)
- Build + tests: `.\gradlew.bat testDebugUnitTest assembleDebug`
- Check a release / publish it: `.\scripts\release.ps1` / `.\scripts\release.ps1 -Publish`
- Connect TV: `.\scripts\connect-tv.ps1 -Ip 192.168.x.x -Port 5555`
- Install + launch: `.\scripts\install-tv.ps1`
- adb lives at `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe` (not on PATH — see scripts/setup-env.ps1)

## Layout
- `domain/` pure logic: Model, PrayerCalculator, ScreenPhase/PhaseEngine
- `ui/` Compose for TV screens + Formatters (Arabic-Indic digits optional)
- `data/Content.kt` rotating texts — every verse/hadith MUST be verified against a trusted source and listed in `docs/texts-review.md`
- `MainActivity` keeps screen on, RTL, 1-second ticker

## Roadmap (next steps)
Feature backlog: `docs/features-backlog.md`. All three phases are implemented (0.3.0 to 0.6.0).
It lists what can be reused from Ahmed's phone app `D:\new project\tasbih` (offline Saudi places, Hijri month
corrections, Hisn al-Muslim texts, fonts). Our prayer times equal that app's exactly for the same coordinates
(26 cities, 2026-2028), so the calculation needs no change.
1. A scholar's review of the displayed texts
2. Ramadan taraweeh display
3. Optional USB GPS receiver for offline time + location
4. Backend sync (when any connection is available, e.g. phone hotspot): content, iqama times, announcements; later central multi-mosque dashboard
5. Admin phone app configuring the screen over local network (no internet)

## Decisions from Ahmed
- Landscape screens. Adhan is visual only.

## Open questions for Ahmed
- One mosque now, or multi-mosque product with central dashboard?
- Which hardware will be bought for production?
