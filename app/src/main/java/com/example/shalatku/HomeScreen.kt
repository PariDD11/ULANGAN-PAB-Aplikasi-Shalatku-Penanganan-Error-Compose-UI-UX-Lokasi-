package com.example.shalatku

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.shalatku.ui.theme.ShalatkuTheme
import kotlinx.coroutines.delay
import java.time.LocalTime

/**
 * @author      masjohncook
 * @status      Development
 *
 * The Home tab: today's schedule plus the Retrofit loading/error/reminder state.
 * Qibla used to live in a side panel here but now has its own bottom-nav
 * tab with a real rotating compass -- see [QiblaScreen] -- so this screen only has
 * the schedule-related content. [expanded] (Material's "expanded" width class)
 * currently has no extra content to show in a second pane; it is kept as a parameter
 * so a future two-pane layout (e.g. schedule + a detail pane) can reuse the breakpoint
 * without touching every call site again.
 */
@Composable
fun HomeScreen(
    prayers: List<Prayer>,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    reminder: String? = null,
    locationName: String? = null,
    locationCoords: Pair<Double, Double>? = null,
    isUpdatingLocation: Boolean = false,
    onRefreshLocation: () -> Unit = {},
    onRetry: () -> Unit = {},
) {
    PrayerList(
        prayers, selectedDay, onSelectDay, isLoading, errorMessage, reminder,
        locationName, locationCoords, isUpdatingLocation, onRefreshLocation, onRetry, modifier
    )
}

/**
 * Renders the Home tab's scrollable content: date strip, hero card, location card,
 * a daily reminder, the loading/error state, and the list of today's prayers.
 */
@Composable
private fun PrayerList(
    prayers: List<Prayer>,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    reminder: String?,
    locationName: String?,
    locationCoords: Pair<Double, Double>?,
    isUpdatingLocation: Boolean,
    onRefreshLocation: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Recomputes every 30s so the highlighted prayer updates live without the user
    // needing to leave and return to Home; nextPrayerName itself is a pure function.
    val now by produceState(initialValue = LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(30_000)
        }
    }
    val nextPrayer = nextPrayerName(prayers, now)

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            DateStrip(sampleDays, selectedDay, onSelectDay, Modifier.padding(bottom = 8.dp))
        }
        item {
            // Visual hierarchy: hero first, then the list, then secondary text.
            HeroCard(sampleDays.getOrNull(selectedDay), Modifier.padding(horizontal = 16.dp))
        }
        item {
            LocationCard(
                locationName = locationName,
                coords = locationCoords,
                isUpdating = isUpdatingLocation,
                onRefresh = onRefreshLocation,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        if (reminder != null) {
            item {
                ReminderCard(reminder, Modifier.padding(horizontal = 16.dp))
            }
        }
        // Real schedule load state: a spinner while in flight, or an error with a
        // retry button -- there is no always-visible debug control anymore.
        if (isLoading) {
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    CircularProgressIndicator()
                }
            }
        }
        if (errorMessage != null) {
            item {
                ErrorCard(
                    message = errorMessage,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    detail = if (prayers == samplePrayers) "Showing a sample schedule instead." else null,
                    onRetry = onRetry
                )
            }
        }
        item {
            Text(
                "Today's prayer times",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        items(prayers, key = { it.name }) { prayer ->
            PrayerCard(
                prayer,
                isNext = prayer.name == nextPrayer,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

/**
 * Card showing the current detected/chosen location and its coordinates.
 * Tapping it triggers [onRefresh] to re-query the device's GPS and update the
 * prayer schedule for the new location.
 */
@Composable
private fun LocationCard(
    locationName: String?,
    coords: Pair<Double, Double>?,
    isUpdating: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onRefresh,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = locationName ?: "Detecting location...",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (coords != null) {
                        Text(
                            text = String.format(java.util.Locale.US, "%.4f, %.4f • Tap to refresh", coords.first, coords.second),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    } else {
                        Text(
                            text = "Tap to fetch current location",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
            if (isUpdating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh location",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Small highlighted card for today's dhikr/tip reminder (see [dailyReminder]).
 * @param reminder the reminder text to show.
 */
@Composable
private fun ReminderCard(reminder: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        )
    ) {
        Text(
            reminder,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(12.dp)
        )
    }
}

/**
 * Hero banner showing the UII logo, the app name, and the selected day's weekday/date,
 * or just the app name and logo when no day is selected.
 *
 * @param day the selected [DayLabel], or null to show a generic title.
 */
@Composable
private fun HeroCard(day: DayLabel?, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.uii_logo),
                contentDescription = "Universitas Islam Indonesia logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(32.dp)
            )
            Box(Modifier.weight(1f)) {
                Text(
                    text = if (day != null) "Shalatku · ${day.weekday} ${day.date}" else "Shalatku",
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }
    }
}

/**
 * Card showing one prayer's name and time. Highlighted with a filled background,
 * bold text, and a "Next" badge when [isNext] is true (see [nextPrayerName]).
 *
 * @param prayer the prayer to display.
 * @param isNext whether this is the next upcoming prayer today.
 */
@Composable
fun PrayerCard(prayer: Prayer, isNext: Boolean = false, modifier: Modifier = Modifier) {
    Card(
        modifier
            .fillMaxWidth()
            // Merges descendants so TalkBack reads "Subuh, 04:35" as one item.
            .semantics(mergeDescendants = true) {
                contentDescription = if (isNext) {
                    "${prayer.name}, ${prayer.time}, next prayer"
                } else {
                    "${prayer.name}, ${prayer.time}"
                }
            },
        shape = RoundedCornerShape(14.dp),
        colors = if (isNext) {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            CardDefaults.cardColors()
        },
        elevation = CardDefaults.cardElevation(defaultElevation = if (isNext) 4.dp else 1.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(prayer.name, style = MaterialTheme.typography.titleMedium)
                if (isNext) {
                    Text(
                        "NEXT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            Text(
                prayer.time,
                style = MaterialTheme.typography.titleMedium,
                color = if (isNext) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

/** Preview of [HomeScreen] with sample prayers. */
@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    ShalatkuTheme {
        HomeScreen(samplePrayers, selectedDay = 2, onSelectDay = {})
    }
}

/** Preview of [HomeScreen] at 2x font scale, for accessibility checks. */
@Preview(showBackground = true, fontScale = 2f)
@Composable
fun HomeScreenLargeFontPreview() {
    ShalatkuTheme {
        HomeScreen(samplePrayers, selectedDay = 2, onSelectDay = {})
    }
}

/** Preview of [HomeScreen] in dark mode. */
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun HomeScreenDarkPreview() {
    ShalatkuTheme {
        HomeScreen(samplePrayers, selectedDay = 2, onSelectDay = {})
    }
}
