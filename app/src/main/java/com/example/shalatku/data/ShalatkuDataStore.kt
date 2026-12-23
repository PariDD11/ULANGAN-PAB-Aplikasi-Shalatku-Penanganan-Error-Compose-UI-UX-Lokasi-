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
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

// Single dataStore property, shared by every setting.
/** The app's single Preferences DataStore instance, shared by every setting. */
val Context.dataStore by preferencesDataStore(name = "shalatku_settings")

/** Preference keys for all settings persisted in [dataStore]. */
object ShalatkuPreferencesKeys {
    val ROUND_SIZE = intPreferencesKey("round_size")

    // Illustrative second key: not a required Shalatku feature, a second worked
    // example living next to ROUND_SIZE, kept here for parity with other examples.
    val SHOW_REMINDER_BADGE = booleanPreferencesKey("show_reminder_badge")

    // Settings screen: which fiqh school AlAdhan uses for Asr timing (0 = Shafii/Maliki/
    // Hanbali, 1 = Hanafi) and which calculation method it uses overall.
    val MADHAB = intPreferencesKey("madhab")
    val CALCULATION_METHOD = intPreferencesKey("calculation_method")

    // Settings screen: master toggle for adzan notifications (per-prayer scheduling
    // is implemented in the Adzan notifications phase; this flag is read by it).
    val ADZAN_NOTIFICATIONS_ENABLED = booleanPreferencesKey("adzan_notifications_enabled")
}
