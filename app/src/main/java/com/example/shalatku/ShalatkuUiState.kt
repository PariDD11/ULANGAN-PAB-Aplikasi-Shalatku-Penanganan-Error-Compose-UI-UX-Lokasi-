package com.example.shalatku

/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */

/**
 * The single immutable snapshot of everything the UI needs to render. Produced and
 * updated exclusively by [ShalatkuViewModel]; screens only ever read from it.
 */
data class ShalatkuUiState(
    val prayers: List<Prayer> = samplePrayers,
    val donePrayers: List<String> = emptyList(),
    // Real Room data once loaded (extends the Log screen); starts as the
    // sample grid so the screen never flashes empty while the first Flow value arrives.
    val weekLog: List<LogCell> = sampleLog,
    val selectedDay: Int = 0,
    val tasbihCount: Int = 0,
    val completedRounds: Int = 0,
    val roundSize: Int = 33,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val reminder: String? = null,
    val qiblaDirection: Double? = null,
    // Settings screen: AlAdhan's school (0 = Shafii/Maliki/Hanbali, 1 = Hanafi) and
    // method codes; changing either re-fetches today's schedule. See SettingsScreen
    // for the full list of calculation methods shown to the user.
    val madhab: Int = 0,
    val calculationMethod: Int = 2,
    val adzanNotificationsEnabled: Boolean = false,
    // Current detected or fallback location name (e.g. "Yogyakarta, Indonesia")
    // and coordinate pair, shown on the Home screen's location card.
    val locationName: String? = null,
    val locationCoords: Pair<Double, Double>? = null,
    val isUpdatingLocation: Boolean = false,
) {
    /** Number of prayers completed today, derived from [donePrayers]. */
    val doneCount: Int
        get() = donePrayers.size
}
