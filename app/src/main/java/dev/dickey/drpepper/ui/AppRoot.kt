package dev.dickey.drpepper.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.dickey.drpepper.PepperApp
import dev.dickey.drpepper.PepperViewModel
import dev.dickey.drpepper.data.EntryDraft
import dev.dickey.drpepper.data.PepperEntry

private enum class Tab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Log("Log", Icons.Filled.Edit),
    History("History", Icons.Filled.List),
    Stats("Stats", Icons.Filled.BarChart),
    Settings("Settings", Icons.Filled.Settings)
}

@Composable
fun AppRoot(app: PepperApp, vm: PepperViewModel) {
    val entries by vm.entries.collectAsState()
    val settings by vm.appSettings.collectAsState()
    var tab by remember { mutableStateOf(Tab.Log) }
    var editing by remember { mutableStateOf<PepperEntry?>(null) }
    var showImport by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t && !showImport,
                        onClick = { showImport = false; tab = t },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) }
                    )
                }
            }
        }
    ) { inner ->
        androidx.compose.foundation.layout.Box(Modifier.padding(inner)) {
            if (showImport) {
                CsvImportScreen(existing = entries, onSave = { vm.addAll(it) }, onBack = { showImport = false })
            } else when (tab) {
                Tab.Log -> LogScreen(
                    recentLocations = entries.map { it.location }.filter { it.isNotBlank() }.distinct().take(6),
                    editing = editing,
                    onSave = { draft: EntryDraft, existing: PepperEntry? ->
                        if (existing == null) vm.add(draft)
                        else vm.update(existing.copy(
                            timestamp = draft.date.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
                            location = draft.location, format = draft.format, variant = draft.variant,
                            sizeOz = draft.sizeOz, quantity = draft.quantity, rating = draft.rating,
                            priceCents = draft.priceCents, notes = draft.notes
                        ))
                        editing = null
                    },
                    onCancelEdit = { editing = null }
                )
                Tab.History -> HistoryScreen(
                    entries = entries,
                    onEdit = { editing = it; tab = Tab.Log },
                    onDelete = { vm.delete(it) }
                )
                Tab.Stats -> StatsScreen(entries)
                Tab.Settings -> SettingsScreen(vm = vm, settings = settings, entries = entries, onImport = { showImport = true })
            }
        }
    }
}