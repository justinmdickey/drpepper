package dev.dickey.drpepper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dickey.drpepper.data.Formats
import dev.dickey.drpepper.data.PepperEntry
import java.time.LocalDate

/**
 * The whole History as a sheet over Home: search, format filter,
 * tap a row to edit. No History tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllEntriesSheet(
    entries: List<PepperEntry>,
    range: ClosedRange<LocalDate>? = null,
    onDismiss: () -> Unit,
    onEdit: (PepperEntry) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<String?>(null) }
    var limit by remember { mutableStateOf(40) }

    val filtered = entries.filter { e ->
        (range == null || e.date() in range) &&
            (filter == null || e.format == filter) &&
            (query.isBlank() || e.location.contains(query, true) || e.variant.contains(query, true) ||
                e.notes.contains(query, true) || e.date().toString().contains(query) ||
                plainDate(e.date()).lowercase().contains(query.lowercase()))
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = FizzPanel) {
        Column(
            Modifier.fillMaxWidth().fillMaxHeight(0.85f).padding(horizontal = 18.dp).padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FizzLabel(
                    if (range != null) "${rangeLabel(range)} · ${filtered.size}"
                    else "All ${filtered.size}"
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Done", color = FizzRed, fontWeight = FontWeight.Bold) }
            }
            FizzField(query, { query = it }, "Search — Sonic, work, home...")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 10.dp)) {
                FizzChip("All", filter == null, { filter = null })
                listOf(Formats.CAN to "Can", Formats.FOUNTAIN to "Fountain").forEach { (k, l) ->
                    FizzChip(l, filter == k, { filter = k })
                }
                FizzChip("Bottle", filter == Formats.BOTTLE || filter?.startsWith("bottle") == true, { filter = Formats.BOTTLE })
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                items(filtered.take(limit)) { e ->
                    EntryRow(e) { onEdit(e) }
                }
                if (filtered.size > limit) {
                    item {
                        TextButton(onClick = { limit += 40 }, modifier = Modifier.fillMaxWidth()) {
                            Text("Load more", color = FizzMuted)
                        }
                    }
                }
            }
        }
    }
}