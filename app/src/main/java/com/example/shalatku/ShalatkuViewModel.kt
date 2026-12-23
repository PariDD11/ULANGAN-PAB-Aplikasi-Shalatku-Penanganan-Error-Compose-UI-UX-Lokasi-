package com.example.shalatku

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shalatku.data.LocationProvider
import com.example.shalatku.data.LocationSource
import com.example.shalatku.data.PrayerCalculationSettingsRepository
import com.example.shalatku.data.PrayerLogDao
import com.example.shalatku.data.PrayerLogEntry
import com.example.shalatku.data.PrayerRepository
import com.example.shalatku.data.RoundSizeRepository
import com.google.gson.stream.MalformedJsonException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.time.LocalDate

/**
 * @author      masjohncook
 * @status      Development
 *
 * Single source of truth for every screen: the UI only ever reads
 * [uiState] and sends an [ShalatkuEvent] through [onEvent] -- it never mutates state
 * directly and never talks to Room/DataStore/Retrofit/location itself.
 *
 * Every dependency is an interface ([PrayerLogDao], [RoundSizeRepository],
 * [PrayerCalculationSettingsRepository], [LocationSource]) rather than a concrete
 * Room/DataStore/Play-Services class, specifically so [ShalatkuViewModelTest] can
 * substitute plain in-memory fakes and run on the JVM with no device or emulator.
 */
class ShalatkuViewModel(
    private val dao: PrayerLogDao,
    private val settingsRepository: RoundSizeRepository,
    private val calculationSettingsRepository: PrayerCalculationSettingsRepository,
    private val locationProvider: LocationSource,
    private val repository: PrayerRepository = PrayerRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShalatkuUiState(reminder = dailyReminder()))
    val uiState: StateFlow<ShalatkuUiState> = _uiState.asStateFlow()

    private var scheduleJob: Job? = null
    private var qiblaJob: Job? = null

    private val today: String get() = LocalDate.now().toString()
    private val last7Days: List<String> get() = (0..6).map { LocalDate.now().minusDays(it.toLong()).toString() }

    init {
        // Room's observeByDate Flow is the single source of truth for donePrayers.
        // togglePrayer()/clearPrayers() only write to the DAO; they never touch
        // _uiState.donePrayers directly, so there is exactly one writer of this field.
        viewModelScope.launch {
            dao.observeByDate(today)
                .catch { showError(LOG_READ_ERROR) }
                .collect { entries ->
                    val done = entries.filter { it.isDone }.map { it.prayerName }
                    _uiState.update { it.copy(donePrayers = done) }
                }
        }
        // Log screen: same table, grouped into the 7-day x 5-prayer grid. Order matches
        // LogScreen's Fixed(7)-column grid: one row per prayer, oldest day first.
        viewModelScope.launch {
            val dates = last7Days.reversed()
            dao.observeByDates(dates)
                .catch { showError(LOG_READ_ERROR) }
                .collect { entries ->
                    val doneSet = entries.filter { it.isDone }.map { it.prayerName to it.date }.toSet()
                    val cells = _uiState.value.prayers.flatMapIndexed { prayerIndex, prayer ->
                        dates.mapIndexed { dayIndex, date ->
                            LogCell(
                                id = prayerIndex * dates.size + dayIndex,
                                done = (prayer.name to date) in doneSet
                            )
                        }
                    }
                    _uiState.update { it.copy(weekLog = cells) }
                }
        }
        // roundSize is persisted via DataStore; this Flow keeps the UI in sync
        // with whatever was last written (and restores it after a restart).
        viewModelScope.launch {
            settingsRepository.roundSize.collect { size ->
                _uiState.update { it.copy(roundSize = size) }
            }
        }
        // Settings screen: keep uiState in sync with whatever is stored, independent
        // of whether anything changed this session (so a restart restores the choice).
        viewModelScope.launch {
            calculationSettingsRepository.madhab.collect { m -> _uiState.update { it.copy(madhab = m) } }
        }
        viewModelScope.launch {
            calculationSettingsRepository.calculationMethod.collect { c ->
                _uiState.update { it.copy(calculationMethod = c) }
            }
        }
        viewModelScope.launch {
            calculationSettingsRepository.adzanNotificationsEnabled.collect { e ->
                _uiState.update { it.copy(adzanNotificationsEnabled = e) }
            }
        }
        // Re-fetch today's schedule whenever the user changes madhab/method in
        // Settings -- drop(1) skips the initial emission, since MainActivity already
        // triggers the first load on launch; this only fires on an actual change.
        viewModelScope.launch {
            combine(calculationSettingsRepository.madhab, calculationSettingsRepository.calculationMethod) { m, c -> m to c }
                .drop(1)
                .collect { loadPrayers() }
        }
    }

    /**
     * The one public entry point for every UI event. Dispatches each [ShalatkuEvent]
     * to its private handler so the UI never needs to know which internal function
     * performs the work.
     * @param event the action triggered by the user or the UI layer.
     */
    fun onEvent(event: ShalatkuEvent) {
        when (event) {
            is ShalatkuEvent.PrayerToggled -> togglePrayer(event.name)
            ShalatkuEvent.PrayersCleared -> clearPrayers()
            is ShalatkuEvent.DaySelected -> selectDay(event.index)
            ShalatkuEvent.TasbihIncremented -> incrementTasbih()
            ShalatkuEvent.TasbihReset -> resetTasbih()
            is ShalatkuEvent.RoundSizeSelected -> setRoundSize(event.size)
            is ShalatkuEvent.DataLoadRequested -> loadPrayers()
            ShalatkuEvent.RefreshLocationRequested -> refreshLocation()
            ShalatkuEvent.QiblaLoadRequested -> loadQibla()
            is ShalatkuEvent.MadhabSelected -> setMadhab(event.madhab)
            is ShalatkuEvent.CalculationMethodSelected -> setCalculationMethod(event.method)
            is ShalatkuEvent.AdzanNotificationsToggled -> setAdzanNotificationsEnabled(event.enabled)
        }
    }

    /**
     * Flips a prayer's completed state for today by writing the opposite of its
     * current state to the DAO. [uiState] updates itself afterward via the
     * `observeByDate` collector in [init], not directly here.
     * @param name the prayer's name to toggle.
     */
    private fun togglePrayer(name: String) {
        val isCurrentlyDone = _uiState.value.donePrayers.contains(name)
        viewModelScope.launch {
            try {
                dao.upsert(PrayerLogEntry(prayerName = name, date = today, isDone = !isCurrentlyDone))
                clearLogWriteError()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showError(LOG_WRITE_ERROR)
            }
        }
    }

    /** Clears every prayer's completed state for today in the DAO. */
    private fun clearPrayers() {
        viewModelScope.launch {
            try {
                dao.clearDate(today)
                clearLogWriteError()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showError(LOG_WRITE_ERROR)
            }
        }
    }

    /** Runs a DataStore [write], showing an error instead of crashing if it fails. */
    private fun saveSetting(write: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                write()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showError(SETTING_WRITE_ERROR)
            }
        }
    }

    /** Puts a user-readable [message] in the UI state for the screens to display. */
    private fun showError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    /** Removes a stale "couldn't save" message once a write succeeds; other errors stay. */
    private fun clearLogWriteError() {
        _uiState.update { if (it.errorMessage == LOG_WRITE_ERROR) it.copy(errorMessage = null) else it }
    }

    /**
     * Records which day is currently selected in the schedule UI.
     * @param index the index of the newly selected day.
     */
    private fun selectDay(index: Int) {
        _uiState.update { it.copy(selectedDay = index) }
    }

    /**
     * Advances the Tasbih counter by one tap. When the count reaches [ShalatkuUiState.roundSize]
     * it rolls over to zero and increments the completed-rounds total.
     */
    private fun incrementTasbih() {
        _uiState.update { state ->
            val next = state.tasbihCount + 1
            if (next == state.roundSize) {
                state.copy(tasbihCount = 0, completedRounds = state.completedRounds + 1)
            } else {
                state.copy(tasbihCount = next)
            }
        }
    }

    /** Resets both the current Tasbih count and the completed-rounds total to zero. */
    private fun resetTasbih() {
        _uiState.update { it.copy(tasbihCount = 0, completedRounds = 0) }
    }

    /**
     * Updates the Tasbih round target and persists it via DataStore so it survives
     * a restart. A new target resets the current count but keeps the completed rounds.
     * @param size the new round target.
     */
    private fun setRoundSize(size: Int) {
        _uiState.update { it.copy(roundSize = size, tasbihCount = 0) }
        saveSetting { settingsRepository.setRoundSize(size) }
    }

    /**
     * Persists the chosen madhab (affects Asr timing) via DataStore. The schedule is
     * re-fetched automatically by the `combine(...).drop(1)` collector in [init].
     * @param madhab the AlAdhan school code.
     */
    private fun setMadhab(madhab: Int) {
        saveSetting { calculationSettingsRepository.setMadhab(madhab) }
    }

    /**
     * Persists the chosen prayer-time calculation method via DataStore. The schedule
     * is re-fetched automatically by the `combine(...).drop(1)` collector in [init].
     * @param method the AlAdhan calculation method code.
     */
    private fun setCalculationMethod(method: Int) {
        saveSetting { calculationSettingsRepository.setCalculationMethod(method) }
    }

    /**
     * Persists whether adzan notifications are enabled via DataStore.
     * @param enabled the new toggle state.
     */
    private fun setAdzanNotificationsEnabled(enabled: Boolean) {
        saveSetting { calculationSettingsRepository.setAdzanNotificationsEnabled(enabled) }
    }

    /**
     * Loads today's real prayer schedule for the device's current (or fallback)
     * location, using the user's chosen madhab/calculation method. On any failure the
     * bundled sample schedule is shown together with an error message.
     */
    private fun loadPrayers() {
        // Only the newest request may write its result: without this, a slow first load
        // could overwrite the schedule for a location that became available later.
        scheduleJob?.cancel()
        scheduleJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isUpdatingLocation = false, errorMessage = null) }
            try {
                val (location, locName) = resolveLocation()
                // Shown before the network call, so the location card is right even offline.
                _uiState.update { it.copy(locationCoords = location, locationName = locName) }
                val prayers = fetchPrayers(location)
                _uiState.update { it.copy(prayers = prayers, isLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        prayers = repository.getFallbackPrayers(),
                        isLoading = false,
                        errorMessage = networkErrorMessage("Couldn't load the prayer schedule.", e)
                    )
                }
            }
        }
    }

    /**
     * Triggered when the user taps the location card on Home: actively refreshes
     * the GPS fix, reverse-geocodes it to a readable name, and reloads prayer times
     * and the Qibla bearing for that location. On failure the schedule and location
     * already on screen are kept, since they still belong together.
     */
    private fun refreshLocation() {
        scheduleJob?.cancel()
        scheduleJob = viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingLocation = true, isLoading = false, errorMessage = null) }
            try {
                val (location, locName) = resolveLocation()
                val prayers = fetchPrayers(location)
                _uiState.update {
                    it.copy(
                        prayers = prayers,
                        locationCoords = location,
                        locationName = locName,
                        isUpdatingLocation = false
                    )
                }
                loadQibla()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUpdatingLocation = false,
                        errorMessage = networkErrorMessage("Couldn't update your location's schedule.", e)
                    )
                }
            }
        }
    }

    /**
     * Fetches the current Qibla bearing for the device's current (or fallback)
     * location and stores it in [uiState]. There is no sample bearing to fall back to:
     * pointing the user in a wrong direction would be worse than showing an error.
     */
    private fun loadQibla() {
        qiblaJob?.cancel()
        qiblaJob = viewModelScope.launch {
            try {
                val location = locationProvider.getLastLocation() ?: LocationProvider.FALLBACK_LOCATION
                val direction = repository.getQiblaDirection(location.first, location.second)
                _uiState.update { it.copy(qiblaDirection = direction) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = networkErrorMessage("Couldn't load the Qibla direction.", e)
                // A schedule error raised by the same outage is the more useful one on Home.
                _uiState.update { it.copy(errorMessage = it.errorMessage ?: message) }
            }
        }
    }

    /** The device's position and its display name, or the clearly labelled default city. */
    private suspend fun resolveLocation(): Pair<Pair<Double, Double>, String> {
        val location = locationProvider.getLastLocation()
            ?: return LocationProvider.FALLBACK_LOCATION to LocationProvider.FALLBACK_NAME
        return location to locationProvider.getLocationName(location.first, location.second)
    }

    /** Fetches the schedule for [location] with the currently selected madhab and method. */
    private suspend fun fetchPrayers(location: Pair<Double, Double>): List<Prayer> {
        val state = _uiState.value
        return repository.getPrayersFromApi(
            location.first, location.second, state.calculationMethod, state.madhab
        )
    }

    /**
     * Turns a technical failure into text a user can act on; raw exception messages such
     * as "Unable to resolve host" never reach the screen.
     * @param what sentence saying which action failed.
     * @param e the failure: no connection, a non-2xx response, or an unreadable body.
     */
    private fun networkErrorMessage(what: String, e: Exception): String = when (e) {
        is HttpException -> "$what The server had a problem (code ${e.code()}). Try again later."
        // Gson's malformed-JSON exception is an IOException too, so it must come first.
        is MalformedJsonException -> "$what The server sent an unexpected reply. Try again later."
        is IOException -> "$what Check your internet connection and try again."
        else -> "$what Something went wrong. Try again later."
    }

    private companion object {
        const val LOG_READ_ERROR = "Couldn't read your prayer log. Restart the app to try again."
        const val SETTING_WRITE_ERROR = "Couldn't save your setting. Please try again."
        const val LOG_WRITE_ERROR = "Couldn't save your prayer log. Please try again."
    }
}
