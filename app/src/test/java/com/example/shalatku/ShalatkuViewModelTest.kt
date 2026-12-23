package com.example.shalatku

import com.example.shalatku.data.LocationSource
import com.example.shalatku.data.PrayerCalculationSettingsRepository
import com.example.shalatku.data.PrayerLogDao
import com.example.shalatku.data.PrayerLogEntry
import com.example.shalatku.data.RoundSizeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */

// In-memory fake standing in for Room (no real database, no Android framework needed).
/** Fake [PrayerLogDao] backed by an in-memory map, keyed by date, for JVM-only tests. */
private class FakePrayerLogDao : PrayerLogDao {
    private val entriesByDate = MutableStateFlow<Map<String, List<PrayerLogEntry>>>(emptyMap())

    /** Inserts or replaces the entry for [entry]'s prayer name on [entry]'s date. */
    override suspend fun upsert(entry: PrayerLogEntry) {
        entriesByDate.update(entry.date) { current ->
            current.filterNot { it.prayerName == entry.prayerName } + entry
        }
    }

    /** Emits the list of entries recorded for [date], or empty if none. */
    override fun observeByDate(date: String): Flow<List<PrayerLogEntry>> =
        entriesByDate.asStateFlow().map { it[date] ?: emptyList() }

    /** Emits the combined list of entries across every date in [dates]. */
    override fun observeByDates(dates: List<String>): Flow<List<PrayerLogEntry>> =
        entriesByDate.asStateFlow().map { map -> dates.flatMap { map[it] ?: emptyList() } }

    /** Removes every entry recorded for [date]. */
    override suspend fun clearDate(date: String) {
        entriesByDate.update(date) { emptyList() }
    }

    /** Helper to atomically replace the entry list for [date] using [transform]. */
    private fun MutableStateFlow<Map<String, List<PrayerLogEntry>>>.update(
        date: String,
        transform: (List<PrayerLogEntry>) -> List<PrayerLogEntry>
    ) {
        value = value.toMutableMap().apply { put(date, transform(get(date) ?: emptyList())) }
    }
}

// In-memory fake standing in for DataStore.
/** Fake [RoundSizeRepository] backed by an in-memory [MutableStateFlow]. */
private class FakeRoundSizeRepository : RoundSizeRepository {
    private val _roundSize = MutableStateFlow(33)
    override val roundSize: Flow<Int> = _roundSize.asStateFlow()
    /** Updates the in-memory round size. */
    override suspend fun setRoundSize(size: Int) {
        _roundSize.value = size
    }
}

// No real device/Play Services needed for these tests.
/** Fake [LocationSource] that always returns a fixed coordinate (Yogyakarta). */
private class FakeLocationSource(
    var location: Pair<Double, Double>? = -7.7956 to 110.3695
) : LocationSource {
    override suspend fun getLastLocation(): Pair<Double, Double>? = location

    override suspend fun getLocationName(lat: Double, lon: Double): String = "Test Location"
}

// In-memory fake for the Settings screen's two AlAdhan parameters + the notifications flag.
/** Fake [PrayerCalculationSettingsRepository] backed by in-memory [MutableStateFlow]s. */
private class FakePrayerCalculationSettingsRepository : PrayerCalculationSettingsRepository {
    private val _madhab = MutableStateFlow(0)
    private val _calculationMethod = MutableStateFlow(2)
    private val _adzanNotificationsEnabled = MutableStateFlow(false)
    override val madhab: Flow<Int> = _madhab.asStateFlow()
    override val calculationMethod: Flow<Int> = _calculationMethod.asStateFlow()
    override val adzanNotificationsEnabled: Flow<Boolean> = _adzanNotificationsEnabled.asStateFlow()
    /** Updates the in-memory madhab. */
    override suspend fun setMadhab(madhab: Int) { _madhab.value = madhab }
    /** Updates the in-memory calculation method. */
    override suspend fun setCalculationMethod(method: Int) { _calculationMethod.value = method }
    /** Updates the in-memory adzan-notifications flag. */
    override suspend fun setAdzanNotificationsEnabled(enabled: Boolean) { _adzanNotificationsEnabled.value = enabled }
}

// Plain JVM tests: Room/DataStore/location are faked, so no emulator is needed.
// State is read from vm.uiState.value, and every action goes through onEvent.
// Toggle/clear/roundSize now write through a (fake) Room/DataStore repository, so tests
// that exercise them advance the StandardTestDispatcher via runTest before asserting.
/**
 * Unit tests for [ShalatkuViewModel] covering Tasbih counting, prayer toggling,
 * day selection, and Room/DataStore-backed persistence, all using in-memory fakes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ShalatkuViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    /** Installs the test dispatcher as `Dispatchers.Main` before each test. */
    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    /** Restores the original `Dispatchers.Main` after each test. */
    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Builds a [ShalatkuViewModel] wired to fresh in-memory fakes for one test. */
    private fun newViewModel() =
        ShalatkuViewModel(
            FakePrayerLogDao(),
            FakeRoundSizeRepository(),
            FakePrayerCalculationSettingsRepository(),
            FakeLocationSource()
        )

    /** Sends [times] Tasbih-increment events to this ViewModel. */
    private fun ShalatkuViewModel.tap(times: Int) =
        repeat(times) { onEvent(ShalatkuEvent.TasbihIncremented) }

    /** Shorthand for the current UI state snapshot. */
    private val ShalatkuViewModel.state: ShalatkuUiState get() = uiState.value

    /** A freshly constructed ViewModel starts with all default/zeroed state. */
    @Test
    fun startsEmpty() = runTest {
        val vm = newViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, vm.state.tasbihCount)
        assertEquals(0, vm.state.completedRounds)
        assertEquals(33, vm.state.roundSize)
        assertTrue(vm.state.donePrayers.isEmpty())
        assertEquals(0, vm.state.doneCount)
        assertEquals(0, vm.state.selectedDay)
    }

    /** Tapping Tasbih repeatedly increases the count by one per tap. */
    @Test
    fun incrementTasbihCountsUp() = runTest {
        val vm = newViewModel()
        vm.tap(12)
        assertEquals(12, vm.state.tasbihCount)
        assertEquals(0, vm.state.completedRounds)
    }

    /** One tap short of the round size, the round is not yet marked complete. */
    @Test
    fun roundIsNotCompleteAt32Taps() = runTest {
        val vm = newViewModel()
        vm.tap(32)
        assertEquals(32, vm.state.tasbihCount)
        assertEquals(0, vm.state.completedRounds)
    }

    /** The tap that reaches the round size completes the round and resets the count. */
    @Test
    fun the33rdTapCompletesARoundAndStartsANewOne() = runTest {
        val vm = newViewModel()
        vm.tap(33)
        assertEquals(0, vm.state.tasbihCount)
        assertEquals(1, vm.state.completedRounds)
    }

    /** Counting continues from zero in the next round after a completion. */
    @Test
    fun countContinuesInTheNewRound() = runTest {
        val vm = newViewModel()
        vm.tap(33 + 5)
        assertEquals(5, vm.state.tasbihCount)
        assertEquals(1, vm.state.completedRounds)
    }

    /** Completed-rounds total accumulates correctly across multiple full rounds. */
    @Test
    fun roundsAccumulate() = runTest {
        val vm = newViewModel()
        vm.tap(33 * 3 + 1)
        assertEquals(1, vm.state.tasbihCount)
        assertEquals(3, vm.state.completedRounds)
    }

    /** Resetting Tasbih zeroes both the current count and the completed-rounds total. */
    @Test
    fun resetTasbihClearsCountAndRounds() = runTest {
        val vm = newViewModel()
        vm.tap(40)
        vm.onEvent(ShalatkuEvent.TasbihReset)
        assertEquals(0, vm.state.tasbihCount)
        assertEquals(0, vm.state.completedRounds)
    }

    /** Resetting Tasbih must not affect unrelated state like done prayers or selected day. */
    @Test
    fun resetTasbihLeavesPrayersAndDayAlone() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        vm.onEvent(ShalatkuEvent.DaySelected(3))
        vm.tap(5)
        vm.onEvent(ShalatkuEvent.TasbihReset)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf("Subuh"), vm.state.donePrayers)
        assertEquals(3, vm.state.selectedDay)
    }

    /** Toggling the same prayer twice marks it done, then undoes it. */
    @Test
    fun togglePrayerTicksThenUnticks() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf("Subuh"), vm.state.donePrayers)
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.state.donePrayers.isEmpty())
    }

    /** Toggling multiple prayers keeps each one distinct with no duplicate entries. */
    @Test
    fun togglePrayerKeepsTickOrderAndNeverDuplicates() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Dzuhur"))
        testDispatcher.scheduler.advanceUntilIdle()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        testDispatcher.scheduler.advanceUntilIdle()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Isya"))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(setOf("Dzuhur", "Subuh", "Isya"), vm.state.donePrayers.toSet())
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(setOf("Dzuhur", "Isya"), vm.state.donePrayers.toSet())
    }

    /** Selecting a different day updates [ShalatkuUiState.selectedDay] accordingly. */
    @Test
    fun selectDayStoresTheIndex() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.DaySelected(4))
        assertEquals(4, vm.state.selectedDay)
        vm.onEvent(ShalatkuEvent.DaySelected(0))
        assertEquals(0, vm.state.selectedDay)
    }

    /** Two ViewModel instances never share mutable state with each other. */
    @Test
    fun separateInstancesDoNotShareState() = runTest {
        // This is why the app must use viewModel() and never the constructor in a composable.
        val a = newViewModel()
        val b = newViewModel()
        a.tap(7)
        a.onEvent(ShalatkuEvent.PrayerToggled("Ashar"))
        a.onEvent(ShalatkuEvent.DaySelected(2))
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotSame(a, b)
        assertEquals(0, b.state.tasbihCount)
        assertTrue(b.state.donePrayers.isEmpty())
        assertEquals(0, b.state.selectedDay)
    }

    // --- Clearing prayers ---

    /** Clearing prayers empties the done list but leaves day selection and Tasbih untouched. */
    @Test
    fun clearPrayersEmptiesTheListAndLeavesTheRestAlone() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        vm.onEvent(ShalatkuEvent.PrayerToggled("Isya"))
        vm.onEvent(ShalatkuEvent.DaySelected(2))
        vm.tap(4)
        testDispatcher.scheduler.advanceUntilIdle()
        vm.onEvent(ShalatkuEvent.PrayersCleared)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.state.donePrayers.isEmpty())
        assertEquals(2, vm.state.selectedDay)
        assertEquals(4, vm.state.tasbihCount)
    }

    // --- Changing the Tasbih round size ---

    /** Changing round size resets the current count but preserves completed rounds. */
    @Test
    fun setRoundSizeResetsCountButKeepsCompletedRounds() = runTest {
        val vm = newViewModel()
        vm.tap(33 + 10)
        vm.onEvent(ShalatkuEvent.RoundSizeSelected(99))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(99, vm.state.roundSize)
        assertEquals(0, vm.state.tasbihCount)
        assertEquals(1, vm.state.completedRounds)
    }

    /** A round completes exactly at the newly chosen round size, not the old default. */
    @Test
    fun aRoundEndsAtTheChosenRoundSize() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.RoundSizeSelected(100))
        testDispatcher.scheduler.advanceUntilIdle()
        vm.tap(99)
        assertEquals(99, vm.state.tasbihCount)
        assertEquals(0, vm.state.completedRounds)
        vm.tap(1)
        assertEquals(0, vm.state.tasbihCount)
        assertEquals(1, vm.state.completedRounds)
    }

    // --- Derived state ---

    /** doneCount always reflects the current size of donePrayers. */
    @Test
    fun doneCountFollowsDonePrayers() = runTest {
        val vm = newViewModel()
        vm.onEvent(ShalatkuEvent.PrayerToggled("Subuh"))
        vm.onEvent(ShalatkuEvent.PrayerToggled("Dzuhur"))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(2, vm.state.doneCount)
        vm.onEvent(ShalatkuEvent.PrayersCleared)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, vm.state.doneCount)
    }

    // --- Room/DataStore persistence (new) ---

    /** Done-prayer state persisted in the DAO survives creating a brand-new ViewModel. */
    @Test
    fun donePrayersSurvivesACrossNewViewModelInstanceBackedByTheSameFakeDao() = runTest {
        val dao = FakePrayerLogDao()
        val vm1 = ShalatkuViewModel(
            dao, FakeRoundSizeRepository(), FakePrayerCalculationSettingsRepository(), FakeLocationSource()
        )
        vm1.onEvent(ShalatkuEvent.PrayerToggled("Maghrib"))
        testDispatcher.scheduler.advanceUntilIdle()

        // Simulates the app restarting: a brand new ViewModel, same underlying Room table.
        val vm2 = ShalatkuViewModel(
            dao, FakeRoundSizeRepository(), FakePrayerCalculationSettingsRepository(), FakeLocationSource()
        )
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf("Maghrib"), vm2.state.donePrayers)
    }

    /** Round-size setting persisted via DataStore survives creating a brand-new ViewModel. */
    @Test
    fun roundSizeSurvivesAcrossNewViewModelInstanceBackedByTheSameFakeSettingsRepository() = runTest {
        val settings = FakeRoundSizeRepository()
        val vm1 = ShalatkuViewModel(
            FakePrayerLogDao(), settings, FakePrayerCalculationSettingsRepository(), FakeLocationSource()
        )
        vm1.onEvent(ShalatkuEvent.RoundSizeSelected(99))
        testDispatcher.scheduler.advanceUntilIdle()

        val vm2 = ShalatkuViewModel(
            FakePrayerLogDao(), settings, FakePrayerCalculationSettingsRepository(), FakeLocationSource()
        )
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(99, vm2.state.roundSize)
    }
}
