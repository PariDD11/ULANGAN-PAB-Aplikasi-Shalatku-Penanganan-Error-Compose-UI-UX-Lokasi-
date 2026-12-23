package com.example.shalatku

/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.shalatku.ui.theme.ShalatkuTheme

/**
 * Secondary destination reached by tapping a prayer row in the Tracker screen.
 * Shows the full name and time for a single [Prayer], or a not-found message when
 * [prayer] is null (e.g. stale navigation state).
 *
 * @param prayer the prayer to display, or null if it could not be resolved.
 * @param onBack callback invoked when the user taps the Back button.
 */
@Composable
fun PrayerDetailScreen(
    prayer: Prayer?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (prayer == null) {
            Text("Prayer not found", style = MaterialTheme.typography.headlineSmall)
        } else {
            Text(prayer.name, style = MaterialTheme.typography.headlineMedium)
            Text(prayer.time, style = MaterialTheme.typography.titleLarge)
        }
        Button(onClick = onBack, modifier = Modifier.padding(top = 16.dp)) {
            Text("Back")
        }
    }
}

/**
 * Shared helper: finds a [Prayer] by its name from the current UI state's prayer list.
 *
 * @param prayers the list of prayers to search.
 * @param name the prayer name to look up.
 * @return the matching [Prayer], or null if no prayer with that name exists.
 */
fun getPrayerByName(prayers: List<Prayer>, name: String): Prayer? =
    prayers.find { it.name == name }

/** Preview of [PrayerDetailScreen] with a sample prayer selected. */
@Preview(showBackground = true)
@Composable
fun PrayerDetailScreenPreview() {
    ShalatkuTheme {
        PrayerDetailScreen(prayer = samplePrayers.first(), onBack = {})
    }
}
