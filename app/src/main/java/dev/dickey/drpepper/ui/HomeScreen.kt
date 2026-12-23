package dev.dickey.drpepper.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dickey.drpepper.data.Formats
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.Stats
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Dashboard home: stat tiles, 14-day bars, recent feed. */
@Composable
fun HomeScreen(
    entries: List<PepperEntry>,
    onSeeAll: () -> Unit,
    onEdit: (PepperEntry) -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        val today = LocalDate.now()
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FizzStat(Stats.total(entries).toString(), "Drinks", Modifier.weight(1f))
            FizzStat(Stats.currentStreak(entries, today).toString(), "Day streak", Modifier.weight(1f))
            FizzStat(Stats.thisMonth(entries, today).toString(), "This month", Modifier.weight(1f))
        }
        FizzCard {
            FizzLabel("Last 14 days")
            AdaptiveBars(entries, today, BarRange.D14, interactive = false, height = 110)
        }
        FizzCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FizzLabel("Recent")
                Spacer(Modifier.weight(1f))
                Text("See all", color = FizzRed, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onSeeAll))
            }
            entries.take(6).forEach { e ->
                EntryRow(e) { onEdit(e) }
            }
            if (entries.isEmpty()) {
                Text("Nothing logged yet. Hit ＋ Drink.", color = FizzMuted, fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 8.dp))
            }
        }
    }
}

/** One recent-entry row: emoji plate, place, date · format. */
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
    val day = d.dayOfMonth
    val suffix = when {
        day in 11..13 -> "th"
        day % 10 == 1 -> "st"
        day % 10 == 2 -> "nd"
        day % 10 == 3 -> "rd"
        else -> "th"
    }
    return "$month $day$suffix"
}
