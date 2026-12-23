/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */
package com.example.shalatku.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// Seam for testability: ShalatkuViewModel depends on this interface, not the concrete
// DataStore-backed class, so unit tests can substitute a plain in-memory fake.
/**
 * Settings the user can change to adjust the Dzikir counter's round size.
 */
interface RoundSizeRepository {
    val roundSize: Flow<Int>
    /**
     * Persists a new round size.
     *
     * @param size the new round size value.
     */
    suspend fun setRoundSize(size: Int)
}

/**
 * Seam for testability (same pattern as [RoundSizeRepository]): the Settings screen's
 * two calculation choices, as plain Int codes matching AlAdhan's API so the repository
 * never has to translate anything -- the UI layer is the only place with display names.
 *
 * - [madhab]: 0 = Shafii/Maliki/Hanbali (AlAdhan `school=0`), 1 = Hanafi (`school=1`).
 *   This changes when Asr starts: Hanafi waits until a shadow is twice an object's
 *   length, the other three schools use one object-length.
 * - [calculationMethod]: AlAdhan's `method` parameter, e.g. 2 = ISNA, 3 = MWL,
 *   4 = Umm al-Qura (Makkah), 5 = Egyptian, 1 = Karachi. See [SettingsScreen] for the
 *   exact list shown to the user.
 */
interface PrayerCalculationSettingsRepository {
    val madhab: Flow<Int>
    val calculationMethod: Flow<Int>
    val adzanNotificationsEnabled: Flow<Boolean>
    /**
     * Persists the selected Asr juristic school.
     *
     * @param madhab 0 = Shafii/Maliki/Hanbali, 1 = Hanafi.
     */
    suspend fun setMadhab(madhab: Int)
    /**
     * Persists the selected AlAdhan calculation method.
     *
     * @param method AlAdhan `method` parameter code.
     */
    suspend fun setCalculationMethod(method: Int)
    /**
     * Persists whether adzan notifications are enabled.
     *
     * @param enabled true to enable adzan notifications.
     */
    suspend fun setAdzanNotificationsEnabled(enabled: Boolean)
}

// Wraps DataStore reads/writes behind a plain repository API, same shape as
// PrayerRepository, so the ViewModel doesn't need to know DataStore exists.
/**
 * DataStore-backed implementation of [RoundSizeRepository] and
 * [PrayerCalculationSettingsRepository], exposing all persisted app settings
 * as Flows plus suspend setters.
 *
 * @param context used to access the app's [dataStore].
 */
class ShalatkuSettingsRepository(private val context: Context) :
    RoundSizeRepository, PrayerCalculationSettingsRepository {

    private val prefs: Flow<androidx.datastore.preferences.core.Preferences> =
        context.dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    override val roundSize: Flow<Int> = prefs.map { it[ShalatkuPreferencesKeys.ROUND_SIZE] ?: 33 }

    override val madhab: Flow<Int> = prefs.map { it[ShalatkuPreferencesKeys.MADHAB] ?: 0 }

    // Default 2 = ISNA, matching the hardcoded value used before this setting existed.
    override val calculationMethod: Flow<Int> =
        prefs.map { it[ShalatkuPreferencesKeys.CALCULATION_METHOD] ?: 2 }

    override val adzanNotificationsEnabled: Flow<Boolean> =
        prefs.map { it[ShalatkuPreferencesKeys.ADZAN_NOTIFICATIONS_ENABLED] ?: false }

    override suspend fun setRoundSize(size: Int) {
        context.dataStore.edit { it[ShalatkuPreferencesKeys.ROUND_SIZE] = size }
    }

    override suspend fun setMadhab(madhab: Int) {
        context.dataStore.edit { it[ShalatkuPreferencesKeys.MADHAB] = madhab }
    }

    override suspend fun setCalculationMethod(method: Int) {
        context.dataStore.edit { it[ShalatkuPreferencesKeys.CALCULATION_METHOD] = method }
    }

    override suspend fun setAdzanNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[ShalatkuPreferencesKeys.ADZAN_NOTIFICATIONS_ENABLED] = enabled }
    }
}
