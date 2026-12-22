package dev.dickey.drpepper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.dickey.drpepper.data.Formats
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.Stats
import java.time.LocalDate

@Composable
fun StatsScreen(entries: List<PepperEntry>) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Stats", style = MaterialTheme.typography.titleLarge)
        if (entries.isEmpty()) {
            Text("Log a few Dr Peppers and your charts show up here.", style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Total", Stats.total(entries).toString(), Modifier.weight(1f))
            StatCard("This week", Stats.thisWeek(entries).toString(), Modifier.weight(1f))
            StatCard("Streak", "${Stats.currentStreak(entries)} days", Modifier.weight(1f))
        }
        if (entries.any { it.rating > 0 }) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Avg rating", "%.1f".format(Stats.averageRating(entries)), Modifier.weight(1f))
                StatCard("Total oz", "%.0f".format(Stats.totalOz(entries)), Modifier.weight(1f))
                StatCard("Days", Stats.daysSinceFirst(entries)?.toString() ?: "—", Modifier.weight(1f))
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Total oz", "%.0f".format(Stats.totalOz(entries)), Modifier.weight(1f))
                StatCard("Days", Stats.daysSinceFirst(entries)?.toString() ?: "—", Modifier.weight(1f))
            }
        }
        Stats.favoriteFormat(entries)?.let { Text("Favorite format: $it", style = MaterialTheme.typography.bodyMedium) }
        Stats.favoriteLocation(entries)?.let { Text("Favorite spot: $it", style = MaterialTheme.typography.bodyMedium) }

        Section("Last 30 days") { LineChart(Stats.lastNDays(entries, 30)) }
        Section("By format") { DonutChart(Stats.byFormat(entries)) }
        Section("By variant") { HorizontalBars(Stats.byVariant(entries)) }
        Section("Top spots") { HorizontalBars(Stats.byLocation(entries)) }
        if (entries.any { it.rating > 0 }) {
            Section("Ratings") {
                HorizontalBars(Stats.ratingDistribution(entries).map { "${it.first} star" to it.second })
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        content()
    }
}