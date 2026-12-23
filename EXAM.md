# Shalatku — Practical Exam

Shalatku is a real, working Android app (prayer schedule, Qibla compass,
prayer tracker, tasbih counter) with **four intentional gaps** left for you
to complete. The app currently builds and runs, but some features are
either unsafe (will crash) or stubbed out (never show real data). Your job
is to fix them so the app becomes a complete, working program again.

Search the codebase for `TODO(Exam Task N)` comments — every gap is marked
exactly where you need to work, with hints on the APIs to use. If you get
stuck, see [CLUES.md](CLUES.md) for deeper, code-level hints per task.

## Setup

1. Open this folder in Android Studio (or run from the command line with
   `ANDROID_HOME` set). Let Gradle sync.
2. Run `./gradlew assembleDebug testDebugUnitTest` to confirm the starting
   point builds and the existing unit tests pass before you change anything.
3. Run the app on an emulator or device (**minSdk 26**). Grant the location
   permission when prompted.

## Task 1 — Error handling (`ShalatkuViewModel.kt`)

None of `loadPrayers()`, `refreshLocation()`, `loadQibla()`, `togglePrayer()`,
or `clearPrayers()` have any error handling. A network failure, a bad API
response, or a database error in any of them will currently **crash the
app**. The two Room `Flow` collectors in `init {}` have the same problem.

**What to do:** add proper `try`/`catch` (or a `.catch { }` operator on the
Flows) so failures update `errorMessage` in the UI state instead of
crashing. For the network functions, fall back to
`PrayerRepository.getFallbackPrayers()` where it makes sense. Catch
`Exception` broadly where appropriate — Retrofit throws different exception
types for a connection failure vs. a bad HTTP response vs. malformed JSON.

## Task 2 — Jetpack Compose (`QiblaScreen.kt`)

`CompassFace()` currently only draws a plain gray ring. The N/E/S/W compass
labels and the Qibla-direction arrow are missing entirely.

**What to do:** using `Canvas`'s `drawText`/`drawLine`/`drawCircle`, draw the
four labels around the ring and an arrow from the center pointing at
`qiblaDirection` degrees. The function's doc comment explains the rotation
math already in place (the whole face rotates with the device heading, so
you only need to place things at a fixed angle). Match the app's UII blue
color (`com.example.shalatku.ui.theme.UiiBlue`) for the arrow, not red.

## Task 3 — UI/UX

This isn't a separate broken feature — it's graded on how well you execute
Tasks 1, 2, and 4. Things we'll look at: does the Qibla compass you draw in
Task 2 look clean and legible (readable label placement, a clear arrowhead,
consistent styling with the rest of the app's Material3 theme)? Does an
error from Task 1 show the user something sensible (not a raw stack trace,
not a silent crash)? Does the location card read naturally once Task 4 is
wired up? Feel free to polish beyond the minimum.

## Task 4 — Location access (`data/LocationProvider.kt`)

`getLastLocation()` always returns the hardcoded `FALLBACK_LOCATION`
(Yogyakarta), and `getLocationName()` always returns a formatted lat/lon
string. Neither ever talks to the device's real GPS, so the app can never
show your actual location or an actual place name.

**What to do:** implement a real location fetch using
`LocationServices.getFusedLocationProviderClient(context)` (either
`client.getCurrentLocation(...)` for an active fix or `client.lastLocation`
for the cached one — wrap the Play Services `Task` in
`suspendCancellableCoroutine`, or add the
`kotlinx-coroutines-play-services` dependency and use `.await()`), and
implement `getLocationName()` with `android.location.Geocoder`. The
`ACCESS_COARSE_LOCATION` permission request is already wired up in
`MainActivity.kt` — you don't need to touch that.

## Grading hints

- Run `./gradlew assembleDebug testDebugUnitTest` before you submit. All 18
  existing unit tests must still pass — they don't test the stubbed-out
  functions directly, so there's no excuse for them to break.
- Test on an emulator or device with the location permission **denied**
  once, to confirm Task 1's error handling (and Task 4's fallback) actually
  works instead of crashing.
- `docs/ASSET_ATTRIBUTION.md` documents the UII logo/colors already in the
  app — you don't need to source any new assets for this exam.
