package dev.dickey.drpepper.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dickey.drpepper.PepperApp
import dev.dickey.drpepper.PepperViewModel
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.Stats

/**
 * Bubble fizz shell: header, Home (dashboard) / Stats / Settings,
 * a floating ＋ Drink button, and the sheets (drink, all entries, import).
 */
@Composable
fun AppRoot(app: PepperApp, vm: PepperViewModel) {
    val entries by vm.entries.collectAsState()
    var tab by remember { mutableStateOf(0) } // 0 home, 1 stats, 2 settings
    var showDrink by remember { mutableStateOf(false) }
    var showAll by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<PepperEntry?>(null) }

    Box(Modifier.fillMaxSize().background(FizzBg)) {
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Dr", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("·", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = FizzRed)
            Text("Pepper", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Box(Modifier.weight(1f)) {}
            Text(
                "${Stats.total(entries)} LOGGED".uppercase(),
                fontSize = 10.sp, letterSpacing = 3.sp, color = FizzMuted
            )
        }
        Box(Modifier.weight(1f)) {
            when (tab) {
                0 -> HomeScreen(
                    entries = entries,
                    onSeeAll = { showAll = true },
                    onEdit = { editing = it }
                )
                1 -> StatsScreen(entries)
                2 -> SettingsScreen(vm = vm, entries = entries, onImport = { showImport = true })
            }
        }
        Row(
            Modifier.fillMaxWidth()
                .background(Color.Black.copy(alpha = .65f))
        ) {
            listOf(Triple("Home", Icons.Filled.Home, 0), Triple("Stats", Icons.Filled.BarChart, 1), Triple("Settings", Icons.Filled.Settings, 2))
                .forEach { (label, icon, index) ->
                Box(
                    Modifier.weight(1f).clickable { tab = index }.padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Image(
                            imageVector = icon,
                            contentDescription = label,
                            modifier = Modifier.size(22.dp),
                            colorFilter = ColorFilter.tint(if (tab == index) FizzRed else FizzMuted)
                        )
                        Text(
                            label, fontSize = 11.sp,
                            fontWeight = if (tab == index) FontWeight.Bold else FontWeight.Normal,
                            color = if (tab == index) FizzRed else FizzMuted
                        )
                    }
                }
            }
        }
    }

    // ＋ Drink floats above the nav.
    Box(
        Modifier
            .align(Alignment.BottomEnd)
            .safeDrawingPadding()
            .padding(end = 16.dp, bottom = 84.dp)
            .clip(RoundedCornerShape(50))
            .background(Brush.linearGradient(listOf(FizzRed, FizzRedDeep)))
            .clickable { showDrink = true }
            .padding(horizontal = 22.dp, vertical = 15.dp)
    ) {
        Text("＋ Drink", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }

    if (showImport) {
        CsvImportScreen(
            existing = entries,
            onSave = { vm.addAll(it) },
            onBack = { showImport = false }
        )
    }
    } // outer Box

    if (showDrink || editing != null) {
        key(editing?.id) {
        DrinkSheet(
            existing = editing,
            recentLocations = entries.map { it.location }.filter { it.isNotBlank() }.distinct().take(4),
            onDismiss = { showDrink = false; editing = null },
            onSave = { draft ->
                if (editing == null) vm.add(draft)
                else vm.update(
                    editing!!.copy(
                        timestamp = if (draft.date == editing!!.date()) editing!!.timestamp
                            else draft.date.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
                        location = draft.location, format = draft.format, variant = draft.variant,
                        sizeOz = draft.sizeOz, quantity = draft.quantity, rating = draft.rating,
                        priceCents = draft.priceCents, notes = draft.notes
                    )
                )
                showDrink = false; editing = null
            },
            onDelete = if (editing != null) {
                { vm.delete(editing!!.id); editing = null; showDrink = false }
            } else null
        )
        }
    }

    if (showAll) {
        AllEntriesSheet(
            entries = entries,
            onDismiss = { showAll = false },
            onEdit = { editing = it; showAll = false }
        )
    }
}