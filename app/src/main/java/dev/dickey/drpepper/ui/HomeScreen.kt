package dev.dickey.drpepper.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dickey.drpepper.data.Formats
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.Stats
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * The whole app on one page: wordmark + gear, range chips scoping every card,
 * hero total, Add drink, Daily/Weekday/Top places charts and the recent feed.
 */
@Composable
fun HomeScreen(
    entries: List<PepperEntry>,
    onAddDrink: () -> Unit,
    onOpenSettings: () -> Unit,
    onSeeAll: () -> Unit,
    onSeeRange: (ClosedRange<LocalDate>) -> Unit,
    onEdit: (PepperEntry) -> Unit
) {
    var range by rememberSaveable { mutableStateOf(DashRange.D30) }
    val today = LocalDate.now()
    // All (days == null) has no cutoff.
    val ranged = range.days?.let { days ->
        entries.filter { !it.date().isBefore(today.minusDays((days - 1).toLong())) }
    } ?: entries

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        // Header: wordmark + gear.
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Dr", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("·", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = FizzRed)
            Text("Pepper", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(44.dp)
                    .clip(CircleShape)
                    .background(FizzCard)
                    .border(1.dp, FizzLine, CircleShape)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    modifier = Modifier.size(20.dp),
                    colorFilter = ColorFilter.tint(FizzMuted)
                )
            }
        }

        // Range chips: scope every card below.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DashRange.entries.forEach { r ->
                FizzChip(r.chipLabel, range == r, onClick = { range = r })
            }
        }

        // Hero: big total + range caption.
        Column {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    Stats.total(ranged).toString(),
                    fontSize = 56.sp, fontWeight = FontWeight.Bold, color = Color.White,
                    lineHeight = 56.sp
                )
                Text(
                    "drinks", fontSize = 15.sp, color = FizzMuted,
                    modifier = Modifier.padding(start = 8.dp, bottom = 7.dp)
                )
            }
            Text(range.heroLabel, fontSize = 12.sp, color = FizzMuted, modifier = Modifier.padding(top = 4.dp))
        }

        // Full-width add button.
        Box(
            Modifier.fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(50))
                .background(FizzRed)
                .clickable(onClick = onAddDrink),
            contentAlignment = Alignment.Center
        ) {
            Text("+ Add drink", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        FizzCard {
            FizzLabel(range.bucketLabel)
            DashboardChart(entries, range, today, onSeeRange = onSeeRange)
        }

        FizzCard {
            FizzLabel("Weekday")
            WeekdayChart(ranged)
        }

        FizzCard {
            FizzLabel("Top places")
            val places = Stats.topPlaces(ranged)
            val max = places.maxOfOrNull { it.second } ?: 1
            places.forEach { (label, value) -> PlaceRow(label, value, max) }
            if (places.isEmpty()) {
                Text("No places logged yet.", color = FizzMuted, fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 8.dp))
            }
        }

        FizzCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FizzLabel("Recent")
                Spacer(Modifier.weight(1f))
                Text(
                    "View all", color = FizzRed, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onSeeAll).padding(bottom = 8.dp)
                )
            }
            ranged.take(5).forEach { e ->
                RecentRow(e) { onEdit(e) }
            }
            if (ranged.isEmpty()) {
                Text("Nothing logged yet. Hit + Add drink.", color = FizzMuted, fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 8.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Recent row: emoji plate, "Jan 14 · place · format", accent ×N when quantity > 1. */
@Composable
fun RecentRow(entry: PepperEntry, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(FizzPanel)
                .border(1.dp, FizzLine, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(emojiFor(entry.format), fontSize = 15.sp)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            "${ShortDate.format(entry.date())} · ${entry.location.ifBlank { "—" }} · ${Formats.label(entry.format).lowercase()}",
            fontSize = 13.sp, color = FizzText, modifier = Modifier.weight(1f), maxLines = 1
        )
        if (entry.quantity > 1) {
            Text("×${entry.quantity}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FizzRed)
        }
    }
}

/** One recent-entry row used by AllEntriesSheet: emoji plate, place, date · format. */
@Composable
fun EntryRow(entry: PepperEntry, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(FizzPanel)
                .border(1.dp, FizzLine, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(emojiFor(entry.format), fontSize = 16.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(entry.location.ifBlank { "—" }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = FizzText)
            Text(
                "${prettyDate(entry.date())} · ${Formats.label(entry.format)}" +
                    if (entry.quantity > 1) " ×${entry.quantity}" else "",
                fontSize = 12.sp, color = FizzMuted
            )
        }
    }
}

fun emojiFor(format: String): String = when {
    format == Formats.CAN -> "🥫"
    format == Formats.FOUNTAIN -> "🥤"
    format.startsWith("bottle") -> "🍾"
    else -> "🥤"
}

fun prettyDate(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> plainDate(d)
    }
}

/** Plain-English date: month full name + day with ordinal suffix, e.g. "January 14th". */
internal fun plainDate(d: LocalDate): String {
    val month = d.month.getDisplayName(TextStyle.FULL, Locale.US)
    return "$month ${d.dayOfMonth}${daySuffix(d.dayOfMonth)}"
}

/** Plain-English range: "January 4th – January 10th", same month collapses to "January 4th – 10th". */
internal fun rangeLabel(range: ClosedRange<LocalDate>): String {
    val start = range.start
    val end = range.endInclusive
    return if (start.month == end.month && start.year == end.year) {
        "${plainDate(start)} – ${end.dayOfMonth}${daySuffix(end.dayOfMonth)}"
    } else {
        "${plainDate(start)} – ${plainDate(end)}"
    }
}

private fun daySuffix(day: Int): String = when {
    day in 11..13 -> "th"
    day % 10 == 1 -> "st"
    day % 10 == 2 -> "nd"
    day % 10 == 3 -> "rd"
    else -> "th"
}