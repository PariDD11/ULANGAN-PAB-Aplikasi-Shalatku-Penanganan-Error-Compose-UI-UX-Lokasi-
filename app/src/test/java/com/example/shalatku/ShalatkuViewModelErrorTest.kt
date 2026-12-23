package com.example.shalatku

import com.example.shalatku.data.LocationSource
import com.example.shalatku.data.PrayerCalculationSettingsRepository
import com.example.shalatku.data.PrayerLogDao
import com.example.shalatku.data.PrayerLogEntry
import com.example.shalatku.data.RoundSizeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** [PrayerLogDao] whose reads and/or writes fail like a broken database would. */
private class FailingDao(private val failReads: Boolean = false, var failWrites: Boolean = false) : PrayerLogDao {
    private fun read(): Flow<List<PrayerLogEntry>> =
        if (failReads) flow { throw IllegalStateException("disk I/O error") } else flowOf(emptyList())

    private fun write() {
        if (failWrites) throw IllegalStateException("disk I/O error")
    }

    override fun observeByDate(date: String) = read()
    override fun observeByDates(dates: List<String>) = read()
    override suspend fun upsert(entry: PrayerLogEntry) = write()
    override suspend fun clearDate(date: String) = write()
}

/** Settings with fixed values; saving the madhab fails like a full disk would. */
private class FixedSettings : RoundSizeRepository, PrayerCalculationSettingsRepository {
    override val roundSize = flowOf(33)
    override val madhab = flowOf(0)
    override val calculationMethod = flowOf(2)
    override val adzanNotificationsEnabled = flowOf(false)
    override suspend fun setRoundSize(size: Int) = Unit
    override suspend fun setMadhab(madhab: Int): Unit = throw IOException("disk full")
    override suspend fun setCalculationMethod(method: Int) = Unit
    override suspend fun setAdzanNotificationsEnabled(enabled: Boolean) = Unit
}

/** Fails before any network request is made, so these tests never go online. */
private class FailingLocation(private val error: Exception) : LocationSource {
    override suspend fun getLastLocation(): Pair<Double, Double>? = throw error
    override suspend fun getLocationName(lat: Double, lon: Double): String = throw error
}

/** Every failure must end up as a readable errorMessage instead of a crash. */
@OptIn(ExperimentalCoroutinesApi::class)
class ShalatkuViewModelErrorTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun newViewModel(
        dao: PrayerLogDao = FailingDao(),
        error: Exception = IOException("Unable to resolve host")
    ): ShalatkuViewModel {
        val settings = FixedSettings()
        return ShalatkuViewModel(dao, settings, settings, FailingLocation(error))
    }

    private fun ShalatkuViewModel.send(event: ShalatkuEvent): ShalatkuUiState {
        onEvent(event)
        dispatcher.scheduler.advanceUntilIdle()
        return uiState.value
    }

    @Test
    fun failedLoadShowsFallbackScheduleAndReadableError() = runTest(dispatcher) {
        val state = newViewModel().send(ShalatkuEvent.DataLoadRequested)
        assertFalse(state.isLoading)
        assertEquals(samplePrayers, state.prayers)
        assertTrue(state.errorMessage!!.contains("internet connection"))
        assertFalse(state.errorMessage.contains("resolve host"))
    }

    @Test
    fun nonIoFailureIsAlsoCaught() = runTest(dispatcher) {
        val state = newViewModel(error = NullPointerException()).send(ShalatkuEvent.DataLoadRequested)
        assertFalse(state.isLoading)
        assertNotNull(state.errorMessage)
    }

    @Test
    fun failedRefreshStopsTheSpinner() = runTest(dispatcher) {
        val state = newViewModel().send(ShalatkuEvent.RefreshLocationRequested)
        assertFalse(state.isUpdatingLocation)
        assertNotNull(state.errorMessage)
    }

    @Test
    fun failedQiblaLoadLeavesDirectionUnknown() = runTest(dispatcher) {
        val state = newViewModel().send(ShalatkuEvent.QiblaLoadRequested)
        assertNull(state.qiblaDirection)
        assertTrue(state.errorMessage!!.contains("Qibla"))
    }

    @Test
    fun failedToggleShowsErrorThatClearsOnceSavingWorks() = runTest(dispatcher) {
        val dao = FailingDao(failWrites = true)
        val vm = newViewModel(dao)
        assertNotNull(vm.send(ShalatkuEvent.PrayerToggled("Subuh")).errorMessage)
        dao.failWrites = false
        assertNull(vm.send(ShalatkuEvent.PrayerToggled("Subuh")).errorMessage)
    }

    @Test
    fun failedClearShowsError() = runTest(dispatcher) {
        val state = newViewModel(FailingDao(failWrites = true)).send(ShalatkuEvent.PrayersCleared)
        assertNotNull(state.errorMessage)
    }

    @Test
    fun failedSettingSaveShowsError() = runTest(dispatcher) {
        val state = newViewModel().send(ShalatkuEvent.MadhabSelected(1))
        assertTrue(state.errorMessage!!.contains("setting"))
    }

    @Test
    fun failedLogReadShowsError() = runTest(dispatcher) {
        val vm = newViewModel(FailingDao(failReads = true))
        dispatcher.scheduler.advanceUntilIdle()
        assertNotNull(vm.uiState.value.errorMessage)
    }
}
