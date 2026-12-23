# Clues

Concrete hints for each `TODO(Exam Task N)` in the codebase — read `EXAM.md`
first for what's being graded; this file is the "how" for students who are
stuck. These are scaffolding hints, not full solutions — you still need to
adapt them to the exact code around each TODO.

## Task 1 — Error handling (`ShalatkuViewModel.kt`)

The general shape every one of the five unsafe functions needs:

```kotlinprivate fun loadPrayers() {
    viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        val madhab = _uiState.value.madhab
        val method = _uiState.value.calculationMethod
        try {
            val location = locationProvider.getLastLocation() ?: LocationProvider.FALLBACK_LOCATION
            val locName = locationProvider.getLocationName(location.first, location.second)
            val prayers = repository.getPrayersFromApi(location.first, location.second, method, madhab)
            _uiState.update {
                it.copy(prayers = prayers, locationCoords = location, locationName = locName, isLoading = false)
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Couldn't load the schedule",
                    prayers = repository.getFallbackPrayers()
                )
            }
        }
    }
}

```

Apply the same pattern (try the real work, catch `Exception`, update
`errorMessage` plus whatever loading flag that function uses) to
`refreshLocation()` and `loadQibla()`.

For `togglePrayer()` and `clearPrayers()`, the DAO calls can also throw
(e.g. a database error) — wrap the `dao.upsert(...)` / `dao.clearDate(...)`
call in a `try`/`catch` the same way.

For the two `Flow` collectors in `init {}`, add `.catch { }` **between**
the Flow and `.collect { }`:

```kotlin
dao.observeByDate(today)
    .catch { e -> _uiState.update { it.copy(errorMessage = e.message ?: "Couldn't read today's log") } }
    .collect { entries -> /* unchanged */ }
```

Why `Exception` and not just `IOException`: Retrofit throws
`retrofit2.HttpException` for a non-2xx HTTP response, and separate
exceptions for malformed JSON. Neither of those is an `IOException`, so
catching only `IOException` still lets those two crash the app.

## Task 2 — Jetpack Compose (`QiblaScreen.kt`)

Inside `CompassFace()`'s `Canvas { ... }` block, after the existing
`drawCircle(...)` call for the ring, you need a `TextMeasurer` (declare it
with `rememberTextMeasurer()` in the composable, above the `Canvas` call —
not inside the draw scope) to draw text:

```kotlin
val textMeasurer = rememberTextMeasurer() // add above Box(...) in CompassFace

// inside Canvas { ... }, after drawCircle(...):
val labelStyle = TextStyle(fontSize = 16.sp, textAlign = TextAlign.Center)
listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0).forEach { (label, angle) ->
    val rad = Math.toRadians(angle - 90.0) // -90 so 0 degrees points up, not right
    val labelCenter = Offset(
        x = center.x + (radius - 24f) * kotlin.math.cos(rad).toFloat(),
        y = center.y + (radius - 24f) * kotlin.math.sin(rad).toFloat()
    )
    val measured = textMeasurer.measure(label, labelStyle)
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(labelCenter.x - measured.size.width / 2f, labelCenter.y - measured.size.height / 2f)
    )
}

// then the arrow, same angle math but using qiblaDirection instead of a fixed list:
val rad = Math.toRadians(qiblaDirection - 90.0)
val tip = Offset(
    x = center.x + (radius - 16f) * kotlin.math.cos(rad).toFloat(),
    y = center.y + (radius - 16f) * kotlin.math.sin(rad).toFloat()
)
drawLine(color = UiiBlue, start = center, end = tip, strokeWidth = 8f)
drawCircle(color = UiiBlue, radius = 10f, center = tip)
```

You'll need these imports: `androidx.compose.ui.text.TextStyle`,
`androidx.compose.ui.text.drawText`, `androidx.compose.ui.text.rememberTextMeasurer`,
`androidx.compose.ui.text.style.TextAlign`, `androidx.compose.ui.unit.sp`,
`com.example.shalatku.ui.theme.UiiBlue`.

**Why the angle math works:** 0 degrees in screen/trig terms points right,
but "0 degrees from north" should point up. Subtracting 90 degrees before
converting to radians rotates the whole coordinate system so that 0 points
up instead — that's the one trick behind every label/arrow placement above.

## Task 3 — UI/UX

No code hints here by design — this is graded on how clean your Task 1/2/4
work looks and reads, not on a separate hidden feature. A couple of concrete
things worth double-checking once you're done:
- Does `errorMessage` ever get shown to the user anywhere, or does it just
  sit in state unused? (Check `HomeScreen.kt`'s existing error-display code
  — it already reads `errorMessage`, so once Task 1 sets it, it should show
  up without any extra work on your part.)
- Does the compass arrow and labels look readable at a glance, or cluttered?

## Task 4 — Location access (`data/LocationProvider.kt`)

The simplest correct implementation uses `suspendCancellableCoroutine` to
adapt Play Services' callback-based `Task` API to a Kotlin `suspend`
function (the project already uses this pattern elsewhere, e.g. in
`ReminderApiService`'s Retrofit calls use coroutines natively, but Play
Services' Location API is still callback-based):

```kotlin
import kotlinx.coroutines.suspendCancellableCoroutine
import com.google.android.gms.location.LocationServices

@SuppressLint("MissingPermission")
override suspend fun getLastLocation(): Pair<Double, Double>? =
    suspendCancellableCoroutine { cont ->
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation
            .addOnSuccessListener { loc ->
                if (cont.isActive) {
                    cont.resumeWith(Result.success(loc?.let { it.latitude to it.longitude }))
                }
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resumeWith(Result.success(null))
            }
    }
```

`client.lastLocation` returns whatever fix the device already has cached
(simple, but can be stale or `null` on a fresh install/emulator). If you
want a more "live" fix instead, look up
`FusedLocationProviderClient.getCurrentLocation(...)`, which actively
requests a new one (it needs a `CurrentLocationRequest` and a
`CancellationTokenSource` — more setup, but more accurate). Either is
acceptable for this exam; `lastLocation` is enough for full credit.

For `getLocationName()`, Android's built-in reverse geocoder:

```kotlin
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

override suspend fun getLocationName(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
    runCatching {
        val geocoder = Geocoder(context, Locale.getDefault())
        @Suppress("DEPRECATION")
        val addresses = geocoder.getFromLocation(lat, lon, 1)
        val addr = addresses?.firstOrNull()
        val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
        listOfNotNull(city, addr?.countryName).joinToString(", ")
    }.getOrDefault(String.format(Locale.US, "%.3f, %.3f", lat, lon))
}
```

`Geocoder.getFromLocation(lat, lon, 1)` does a blocking network/DB lookup,
so it must run on `Dispatchers.IO`, not the main thread — forgetting that
is a common `NetworkOnMainThreadException` crash.

Don't forget: on the emulator, set a mock location (Extended Controls →
Location, or `adb emu geo fix <lon> <lat>`) before testing, otherwise you'll
likely get the emulator's default Mountain View, CA fix instead of
something recognizable.
