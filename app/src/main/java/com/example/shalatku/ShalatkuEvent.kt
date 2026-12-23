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
 * Every user action the UI can send to [ShalatkuViewModel.onEvent]. Using a single
 * sealed interface keeps all possible events explicit and exhaustively handled.
 */
sealed interface ShalatkuEvent {
    /** User tapped a prayer row in Tracker to toggle it done/not-done. @param name the prayer's name. */
    data class PrayerToggled(val name: String) : ShalatkuEvent
    /** User tapped "clear" in Tracker to unmark every prayer for today. */
    data object PrayersCleared : ShalatkuEvent
    /** User picked a different day in the schedule. @param index the selected day's index. */
    data class DaySelected(val index: Int) : ShalatkuEvent
    /** User tapped the Tasbih counter once. */
    data object TasbihIncremented : ShalatkuEvent
    /** User asked to reset the Tasbih count and completed-rounds total back to zero. */
    data object TasbihReset : ShalatkuEvent
    /** User chose a new Tasbih round target. @param size the new round size. */
    data class RoundSizeSelected(val size: Int) : ShalatkuEvent

    // Retry button on Home, shown only when the last load failed.
    /** Requests (re)loading today's prayer schedule from the API. */
    data object DataLoadRequested : ShalatkuEvent
    /** User tapped the location card on Home to refresh current device location. */
    data object RefreshLocationRequested : ShalatkuEvent
    /** Requests loading the current Qibla direction. */
    data object QiblaLoadRequested : ShalatkuEvent

    // Settings screen: changing either one re-fetches the schedule with the new
    // AlAdhan method/school so the user sees the effect immediately.
    /** User changed the madhab (affects Asr timing). @param madhab the AlAdhan school code. */
    data class MadhabSelected(val madhab: Int) : ShalatkuEvent
    /** User changed the prayer-time calculation method. @param method the AlAdhan method code. */
    data class CalculationMethodSelected(val method: Int) : ShalatkuEvent

    // Settings screen: per-prayer adzan notification toggle.
    /** User toggled adzan notifications on/off. @param enabled the new toggle state. */
    data class AdzanNotificationsToggled(val enabled: Boolean) : ShalatkuEvent
}
