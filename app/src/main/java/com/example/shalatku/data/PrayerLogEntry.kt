/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */
package com.example.shalatku.data

import androidx.room.Entity
import androidx.room.PrimaryKey

// Replaces donePrayers living only in in-memory StateFlow with a real table,
// so the checklist survives an app restart.
/**
 * Room entity recording whether a given prayer was marked done on a given
 * date, so the prayer checklist survives an app restart.
 *
 * @property id auto-generated row id.
 * @property prayerName the prayer this row tracks (e.g. "Subuh").
 * @property date the day this entry applies to, ISO yyyy-MM-dd.
 * @property isDone whether the prayer was marked done for that date.
 */
@Entity(tableName = "prayer_log")
data class PrayerLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val prayerName: String,
    val date: String, // ISO yyyy-MM-dd
    val isDone: Boolean
)
