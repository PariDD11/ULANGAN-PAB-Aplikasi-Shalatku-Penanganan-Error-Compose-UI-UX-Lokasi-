package com.example.shalatku

import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */

/** A single named prayer and its scheduled time, e.g. "Subuh" at "04:35". */
data class Prayer(val name: String, val time: String)

/** Sample list of the five daily prayers, used for previews and demo data. */
val samplePrayers = listOf(
    Prayer("Subuh", "04:35"),
    Prayer("Dzuhur", "11:50"),
    Prayer("Ashar", "15:10"),
    Prayer("Maghrib", "17:55"),
    Prayer("Isya", "19:05"),
)

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Finds the next upcoming prayer in [prayers] relative to [now], for highlighting on
 * Home. Prayer times are stored as plain "HH:mm" strings (see [Prayer.time]), parsed
 * here rather than in the UI layer so [HomeScreen] stays a pure rendering function.
 *
 * If every prayer today has already passed (or [prayers] has no parseable times),
 * returns the first prayer in the list -- i.e. tomorrow's first prayer, same as how
 * a real daily schedule wraps around after Isya.
 *
 * @param prayers today's schedule, in order (Subuh..Isya).
 * @param now the time to compare against; defaults to the current wall-clock time.
 * @return the next prayer's name, or null if [prayers] is empty.
 */
fun nextPrayerName(prayers: List<Prayer>, now: LocalTime = LocalTime.now()): String? {
    val upcoming = prayers
        .mapNotNull { prayer ->
            runCatching { LocalTime.parse(prayer.time, timeFormatter) }.getOrNull()?.let { prayer to it }
        }
        .filter { (_, time) -> time.isAfter(now) }
        .minByOrNull { (_, time) -> time }
    return upcoming?.first?.name ?: prayers.firstOrNull()?.name
}
