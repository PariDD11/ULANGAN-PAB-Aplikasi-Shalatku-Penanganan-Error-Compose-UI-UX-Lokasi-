/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */
package com.example.shalatku.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for the prayer_log table backing the prayer checklist and log
 * screens.
 */
@Dao
interface PrayerLogDao {

    /**
     * Inserts or replaces a prayer log entry.
     *
     * @param entry the entry to persist.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PrayerLogEntry)

    // Observable read: no suspend needed, Room keeps this Flow updated whenever
    // the underlying table changes.
    /**
     * Observes prayer log entries for a single date.
     *
     * @param date the date to observe, ISO yyyy-MM-dd.
     * @return a Flow emitting the matching entries whenever the table changes.
     */
    @Query("SELECT * FROM prayer_log WHERE date = :date")
    fun observeByDate(date: String): Flow<List<PrayerLogEntry>>

    // Powers the Log screen's 7-day grid: one Flow across a set of dates instead of
    // re-querying per day.
    /**
     * Observes prayer log entries across multiple dates at once.
     *
     * @param dates the dates to observe, ISO yyyy-MM-dd.
     * @return a Flow emitting all matching entries whenever the table changes.
     */
    @Query("SELECT * FROM prayer_log WHERE date IN (:dates)")
    fun observeByDates(dates: List<String>): Flow<List<PrayerLogEntry>>

    // One-shot write
    /**
     * Deletes all prayer log entries for a given date.
     *
     * @param date the date to clear, ISO yyyy-MM-dd.
     */
    @Query("DELETE FROM prayer_log WHERE date = :date")
    suspend fun clearDate(date: String)
}
