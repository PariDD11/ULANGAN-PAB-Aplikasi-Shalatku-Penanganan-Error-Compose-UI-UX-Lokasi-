package com.example.shalatku

/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.shalatku.ui.theme.ShalatkuTheme

/**
 * Stateless screen that lists today's prayers with checkboxes and shows how many
 * are done. Reports taps up via callbacks; the ViewModel owns the actual done-state
 * and clearing logic.
 *
 * @param prayers the prayers to display.
 * @param donePrayers names of prayers already marked done.
 * @param doneCount number of prayers done today, shown in the summary text.
 * @param onToggle invoked with a prayer name when its checkbox is tapped.
 * @param onClear invoked when the "Clear all" button is tapped.
 * @param onPrayerClick invoked with a prayer name when its row is tapped, to open detail.
 * @param errorMessage shown above the list when not null, e.g. after a failed save.
 */
@Composable
fun TrackerScreen(
    prayers: List<Prayer>,
    donePrayers: List<String>,
    doneCount: Int,
    onToggle: (String) -> Unit,
    onClear: () -> Unit,
    onPrayerClick: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    errorMessage: String? = null
) {
    LazyColumn(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Prayer Tracker", style = MaterialTheme.typography.headlineMedium)
            Text(
                "$doneCount of ${prayers.size} prayers done today",
                style = MaterialTheme.typography.bodyLarge
            )
            // The screen only reports the tap; the ViewModel clears the list.
            OutlinedButton(onClick = onClear) { Text("Clear all") }
            if (errorMessage != null) {
                ErrorCard(errorMessage, Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(16.dp))
        }
        items(prayers, key = { it.name }) { prayer ->
            val done = prayer.name in donePrayers
            Row(
                // 48dp row, and one TalkBack node that says the name and the done state.
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { onPrayerClick(prayer.name) } // Opens the Prayer Detail screen
                    .semantics(mergeDescendants = true) {
                        stateDescription = if (done) "Done" else "Not done"
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = done,
                    onCheckedChange = { onToggle(prayer.name) }
                )
                Text(prayer.name, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** Preview of [TrackerScreen] with two of five prayers marked done. */
@Preview(showBackground = true)
@Composable
fun TrackerScreenPreview() {
    ShalatkuTheme {
        TrackerScreen(
            prayers = samplePrayers,
            donePrayers = listOf("Subuh", "Dzuhur"),
            doneCount = 2,
            onToggle = {},
            onClear = {}
        )
    }
}
