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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.shalatku.ui.theme.ShalatkuTheme

/** The three round-size targets the user can choose from (33, 99, or 100 counts). */
private val roundSizeOptions = listOf(33, 99, 100)

/**
 * Stateless tasbih counter screen: shows the current count and round progress, and
 * reports taps up via callbacks. The ViewModel owns the count and the round rule.
 *
 * @param count current tally within the active round.
 * @param rounds number of completed rounds.
 * @param roundSize the currently selected round target (33, 99, or 100).
 * @param onIncrement invoked when the "+1" button is tapped.
 * @param onReset invoked when the "Reset" button is tapped.
 * @param onSelectRoundSize invoked with the chosen size when a chip is tapped.
 */
@Composable
fun TasbihScreen(
    count: Int,
    rounds: Int,
    roundSize: Int,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onSelectRoundSize: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Tasbih", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        Text("$count", style = MaterialTheme.typography.displayLarge)
        Text("Rounds: $rounds", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))
        // No `if` about the target here: the screen shows numbers and calls onSelectRoundSize.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            roundSizeOptions.forEach { size ->
                FilterChip(
                    selected = roundSize == size,
                    onClick = { onSelectRoundSize(size) },
                    label = { Text("$size") }
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onIncrement) { Text("+1") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onReset) { Text("Reset") }
    }
}

/** Preview of [TasbihScreen] mid-count with the 33 round size selected. */
@Preview(showBackground = true)
@Composable
fun TasbihScreenPreview() {
    ShalatkuTheme {
        TasbihScreen(
            count = 12,
            rounds = 2,
            roundSize = 33,
            onIncrement = {},
            onReset = {},
            onSelectRoundSize = {}
        )
    }
}
