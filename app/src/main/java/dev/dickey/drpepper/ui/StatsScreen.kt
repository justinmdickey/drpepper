package dev.dickey.drpepper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dickey.drpepper.data.Formats
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.Stats
import java.time.LocalDate

/** Stats tab: range chips, counts, adaptive bars, format/spot bars, day-of-week, first sip. */
@Composable
fun StatsScreen(entries: List<PepperEntry>) {
    var range by rememberSaveable { mutableStateOf(BarRange.D14) } // 14d, 90d, 1y
    val today = LocalDate.now()
    val rangeDays = when (range) {
        BarRange.D14 -> 14
        BarRange.W90 -> 90
        BarRange.M365 -> 365
    }
    val ranged = entries.filter { !it.date().isBefore(today.minusDays((rangeDays - 1).toLong())) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FizzChip("14d", range == BarRange.D14, onClick = { range = BarRange.D14 })
            FizzChip("90d", range == BarRange.W90, onClick = { range = BarRange.W90 })
            FizzChip("1y", range == BarRange.M365, onClick = { range = BarRange.M365 })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FizzStat(Stats.total(ranged).toString(), "Drinks · ${if (rangeDays == 365) "1y" else "${rangeDays}d"}", Modifier.weight(1f))
            FizzStat("%.1f".format(Stats.perDay(ranged, rangeDays, today)), "Drinks per day", Modifier.weight(1f))
            FizzStat("%.0f".format(Stats.totalOz(ranged)), "Oz poured", Modifier.weight(1f))
        }

        FizzCard {
            FizzLabel(if (range == BarRange.D14) "Last 14 days" else if (range == BarRange.W90) "Last 90 days" else "Last 12 months")
            AdaptiveBars(entries, today, range)
        }

        FizzCard {
            FizzLabel("By format · drinks")
            val byFormat = Stats.byFormat(ranged)
            val max = byFormat.maxOfOrNull { it.second } ?: 1
            byFormat.forEach { (key, value) -> HBarRow(Formats.label(key), value, max) }
        }

        FizzCard {
            FizzLabel("Top spots · drinks")
            val spots = Stats.byLocation(ranged)
            val max = spots.maxOfOrNull { it.second } ?: 1
            spots.forEach { (label, value) -> HBarRow(label, value, max) }
        }

        FizzCard {
            FizzLabel("By day of week")
            val dow = Stats.byDayOfWeek(ranged)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FizzBars(dow.map { dev.dickey.drpepper.data.DayCount(today, it) }, Modifier.fillMaxWidth(), height = 70)
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                    Text(it, Modifier.weight(1f), fontSize = 10.sp, color = FizzMuted,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                Text("drinks per day", fontSize = 10.sp, color = FizzMuted)
            }
        }

        Stats.firstEntry(entries)?.let { first ->
            FizzCard {
                Column(Modifier.fillMaxWidth()) {
                    Text("FIRST SIP", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
                        color = FizzLabel, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                    Text(
                        "${plainDate(first.date())} · ${first.location.ifBlank { "—" }} ${Formats.label(first.format).lowercase()}",
                        color = FizzText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(Modifier.height(140.dp))
    }
}