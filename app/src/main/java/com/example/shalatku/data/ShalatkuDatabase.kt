/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */
package com.example.shalatku.data

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * The app's single Room database, holding the prayer log table.
 */
@Database(entities = [PrayerLogEntry::class], version = 1, exportSchema = false)
abstract class ShalatkuDatabase : RoomDatabase() {
    /**
     * @return the DAO for reading/writing prayer log entries.
     */
    abstract fun prayerLogDao(): PrayerLogDao
}
