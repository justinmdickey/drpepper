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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dickey.drpepper.data.Formats
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.Stats
import java.time.LocalDate

/** Stats tab: range toggle, counts, format/spot bars, day-of-week, first sip. */
@Composable
fun StatsScreen(entries: List<PepperEntry>) {
    var range by remember { mutableStateOf(30) } // 30, 90, 365, 0 = all
    val today = LocalDate.now()
    val ranged = if (range == 0) entries else entries.filter { !it.date().isBefore(today.minusDays((range - 1).toLong())) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30 to "30d", 90 to "90d", 365 to "1y", 0 to "All").forEach { (r, label) ->
                FizzChip(label, range == r, { range = r })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FizzStat(Stats.total(ranged).toString(), if (range == 0) "Total" else "In ${if (range == 365) "1y" else "${range}d"}", Modifier.weight(1f))
            FizzStat("%.1f".format(Stats.perDay(ranged, if (range == 0) 365 else range, today)), "Per day", Modifier.weight(1f))
            FizzStat("%.0f".format(Stats.totalOz(ranged)), "Oz", Modifier.weight(1f))
        }

        FizzCard {
            FizzLabel(if (range == 0) "All time" else "Last $range days")
            FizzBars(Stats.lastNDays(ranged, if (range == 0) 365 else range, today))
        }

        FizzCard {
            FizzLabel("By format")
            val byFormat = Stats.byFormat(ranged)
            val max = byFormat.maxOfOrNull { it.second } ?: 1
            byFormat.forEach { (key, value) -> HBarRow(Formats.label(key), value, max) }
        }

        FizzCard {
            FizzLabel("Top spots")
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
        }

        Stats.firstEntry(entries)?.let { first ->
            FizzCard {
                Column(Modifier.fillMaxWidth()) {
                    Text("FIRST SIP", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
                        color = FizzLabel, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                    Text(
                        "${first.date()} · ${first.location.ifBlank { "—" }} ${Formats.label(first.format).lowercase()}",
                        color = FizzText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(Modifier.height(140.dp))
    }
}