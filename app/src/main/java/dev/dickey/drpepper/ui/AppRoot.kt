package dev.dickey.drpepper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.dickey.drpepper.PepperApp
import dev.dickey.drpepper.PepperViewModel
import dev.dickey.drpepper.data.PepperEntry
import java.time.LocalDate

/**
 * Single-page shell: HomeScreen is the whole app. Settings opens as a full-screen
 * overlay; the sheets (drink, all entries, import) float over everything.
 */
@Composable
fun AppRoot(app: PepperApp, vm: PepperViewModel) {
    val entries by vm.entries.collectAsState()
    var showDrink by remember { mutableStateOf(false) }
    var showAll by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<PepperEntry?>(null) }
    var logRange by remember { mutableStateOf<ClosedRange<LocalDate>?>(null) }

    Box(Modifier.fillMaxSize().background(FizzBg)) {
        HomeScreen(
            entries = entries,
            onAddDrink = { showDrink = true },
            onOpenSettings = { showSettings = true },
            onSeeAll = { logRange = null; showAll = true },
            onSeeRange = { r -> logRange = r; showAll = true },
            onEdit = { editing = it }
        )

        if (showSettings) {
            Box(Modifier.fillMaxSize().background(FizzBg)) {
                SettingsScreen(
                    app = app,
                    vm = vm,
                    entries = entries,
                    onImport = { showImport = true },
                    onClose = { showSettings = false }
                )
            }
        }

        // Import must live inside this Box: as a sibling after it, inside
        // UpdateBanner's Column, it stacks below the full-size Box and is
        // rendered off-screen, so tapping Import appeared to do nothing.
        if (showImport) {
            CsvImportScreen(
                existing = entries,
                onSave = { vm.addAll(it) },
                onBack = { showImport = false }
            )
        }
    }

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
            range = logRange,
            onDismiss = { showAll = false; logRange = null },
            onEdit = { editing = it; showAll = false }
        )
    }

}