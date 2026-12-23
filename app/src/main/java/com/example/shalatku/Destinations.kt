package com.example.shalatku

import kotlinx.serialization.Serializable

/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */

// Top-level destinations: reachable at any time from the bottom NavigationBar.
/** The Home tab: today's prayer schedule and reminder. */
@Serializable
object Home

/** The Tracker tab: lets the user tick off each prayer as completed today. */
@Serializable
object Tracker

/** The Tasbih tab: a digital counter for dhikr rounds. */
@Serializable
object Tasbih

// Aliased to avoid colliding with android.util.Log.
/** The Log tab: a 7-day x 5-prayer history grid of completed prayers. */
@Serializable
object Log

// Own bottom-nav destination: a live compass pointing to the Qibla bearing.
/** The Qibla tab: shows a live compass bearing toward the Qibla. */
@Serializable
object Qibla

// Reached via the hamburger menu on Home, not the bottom NavigationBar: calculation
// method / madhab (affects Asr timing), adzan notification toggles, and app version.
/** The Settings screen: calculation method, madhab, and notification preferences. */
@Serializable
object Settings

// Secondary destination: only reachable from inside Tracker.
/**
 * Secondary destination showing full detail for a single prayer.
 * @param name the prayer's name, used to look it up in the current schedule.
 */
@Serializable
data class PrayerDetail(val name: String)
