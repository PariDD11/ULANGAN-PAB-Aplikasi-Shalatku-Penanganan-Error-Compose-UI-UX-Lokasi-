# Shalatku

**Shalatku** is an Android prayer-companion app: real daily prayer times for
your location, a live Qibla compass, a persistent prayer checklist, a tasbih
(dhikr) counter, and UII-branded visuals. No login, no account — fully usable
offline after the first successful load (falls back to a fixed location and
sample schedule if network or location access isn't available).

Package `com.example.shalatku`.

> **This is a practical-exam starter.** The app builds and runs, but four
> features are intentionally incomplete (error handling, the Qibla compass
> drawing, overall UI/UX polish, and real location access). See
> [EXAM.md](EXAM.md) for the task list — search the source for
> `TODO(Exam Task N)` comments for exactly where to work.


## Features

- **Home** — today's prayer schedule from the free [AlAdhan
  API](https://aladhan.com/), using the device's current location (falls
  back to Yogyakarta if location access isn't available). Highlights the
  next upcoming prayer, shows a location card (tap to re-detect your
  location), a daily reminder, and a retry button if the network call fails.
- **Qibla** — a live rotating compass pointing toward the Qibla, driven by
  the device's rotation-vector sensor.
- **Tracker** — toggle each prayer done for today; tapping a row opens
  **Prayer Detail**. Backed by Room, so it survives an app restart.
- **Tasbih** — a dhikr counter with a selectable round size (33/99/100),
  persisted via DataStore.
- **Log** — a 7-day x 5-prayer history grid, backed by Room.
- **Settings** — choose your madhab (affects Asr timing) and one of 8
  calculation methods (MWL, ISNA, Egyptian, Umm al-Qura, Karachi, Tehran,
  Singapura, Kemenag RI), toggle adzan notifications, and see the app
  version. Every choice persists and automatically re-fetches the schedule.
- **UII branding** — official UII blue/gold color palette and logo
  throughout, with a matching launcher icon (see
  `docs/ASSET_ATTRIBUTION.md` for the logo's source and license).

## Architecture

```
MainActivity.kt / ShalatkuApp()      top-level NavHost + NavigationBar + hamburger menu
ShalatkuViewModel.kt                 single source of truth; onEvent() entry point
ShalatkuUiState.kt / ShalatkuEvent.kt state + the events the UI can send
data/
  PrayerLogEntry.kt, PrayerLogDao.kt,     Room: persists the done-prayer checklist
  ShalatkuDatabase.kt, DatabaseProvider.kt and 7-day history
  ShalatkuDataStore.kt,                   DataStore: persists tasbih round size
  ShalatkuSettingsRepository.kt           and the Settings-screen choices
  (+ RoundSizeRepository / PrayerCalculationSettingsRepository interfaces)
  Reminder.kt, ReminderApiService.kt,     Retrofit: a small networking reference
  RetrofitClient.kt                       client (not used for the Home reminder,
                                           which is local content — see DailyReminder.kt)
  PrayerScheduleApiService.kt,            Retrofit: real schedule + Qibla direction
  AladhanClient.kt                        (AlAdhan API, no key required)
  LocationProvider.kt                     device location (active fresh-fix request
  (+ LocationSource interface)            with a cached fallback) + reverse geocoding
  PrayerRepository.kt                     ties the API clients together
Destinations.kt                          Navigation routes for all 7 destinations
HomeScreen.kt, TrackerScreen.kt,         screens (stateless, state hoisted from
TasbihScreen.kt, LogScreen.kt,           ShalatkuApp via ShalatkuViewModel)
QiblaScreen.kt, SettingsScreen.kt,
PrayerDetailScreen.kt
DailyReminder.kt                         local, curated daily dhikr/tip content
```

`ShalatkuViewModel`'s constructor takes `dao: PrayerLogDao`, `settingsRepository:
RoundSizeRepository`, `calculationSettingsRepository:
PrayerCalculationSettingsRepository`, `locationProvider: LocationSource`, and
`repository: PrayerRepository = PrayerRepository()`. Every one of the first
four is an interface specifically so the ViewModel is unit-testable with
plain in-memory fakes (see `ShalatkuViewModelTest.kt`) without touching Room,
DataStore, or Play Services at all. Error handling throughout the ViewModel
catches broadly (not just network `IOException`, but bad HTTP responses and
malformed JSON too) and the two Room `Flow` collectors have their own
`.catch{}`, so a flaky connection, a bad API response, or a database hiccup
surfaces as a message instead of crashing the app.

## Open and build

1. Install Android Studio and let it install **Android SDK Platform 37**
   (`compileSdk = 37`) when it asks.
2. **File > Open** and choose this folder. Android Studio creates
   `local.properties` itself (git-ignored).
3. Wait for Gradle sync — dependencies include `navigation-compose`,
   `kotlinx-serialization-json`, `retrofit` + `converter-gson`,
   `room-runtime`/`room-ktx`/`room-compiler` (via the `ksp` plugin, not
   `kapt`), `datastore-preferences`, `play-services-location`. Use a JDK 17+
   (the bundled one is fine).
4. Run on an emulator or phone (**minSdk 26**). Grant the location
   permission when prompted (Home's schedule/Qibla still work without it,
   using the Yogyakarta fallback).

Command line (needs `ANDROID_HOME` or `local.properties` with
`sdk.dir=...`):

```bash
./gradlew assembleDebug testDebugUnitTest
```

## Versions

| Item | Version |
|---|---|
| Android Gradle Plugin | 9.4.1 |
| Kotlin | 2.3.21 |
| Compose BOM | 2026.09.00 |
| Navigation Compose | 2.10.2 |
| kotlinx-serialization-json | 1.11.0 |
| Retrofit / converter-gson | 3.0.0 |
| Room (+ KSP) | 2.7.1 |
| DataStore Preferences | 1.1.1 |
| Play Services Location | 21.3.0 |
| compileSdk / targetSdk / minSdk | 37 / 36 / 26 |

## Known limits / what's left before a Play Store release

- **Adzan notifications** — the Settings toggle exists, but there is no
  `AlarmManager`/notification scheduling or bundled adhan audio yet.
- **Nearest mosque list** — not implemented.
- **Launcher icon** is a simple vector shape (crescent + star in UII
  colors), not a fully designed brand mark.
- **No automated UI/instrumented tests** — only the ViewModel's JVM unit
  tests (with fakes) exist; nothing exercises real Compose UI, Room's real
  SQLite behavior, or an actual network call end-to-end via instrumentation.
- **ProGuard/R8 is on for release** (`isMinifyEnabled = true`,
  `isShrinkResources = true`) with keep rules for Retrofit/Gson reflection
  and Room entities in `proguard-rules.pro` — `assembleRelease` builds
  clean, but the resulting APK is unsigned.
- **Play Store submission itself** (Play Console account, signing key,
  privacy policy, store listing copy/screenshots) is out of scope here —
  the code is ready to test and iterate on, not submitted yet.
- A ViewModel survives rotation, not process death — Room/DataStore
  persistence is what survives process death/app restart, by design.
