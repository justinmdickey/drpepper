package dev.dickey.drpepper.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.dickey.drpepper.data.Formats
import dev.dickey.drpepper.data.PepperEntry

@Composable
fun HistoryScreen(
    entries: List<PepperEntry>,
    onEdit: (PepperEntry) -> Unit,
    onDelete: (Long) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var formatFilter by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<PepperEntry?>(null) }

    val filtered = entries.filter { e ->
        (formatFilter == null || e.format == formatFilter) &&
            (query.isBlank() || e.location.contains(query, true) || e.variant.contains(query, true) ||
                e.notes.contains(query, true) || e.date().toString().contains(query))
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("History", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text("Search") }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            FilterChip(selected = formatFilter == null, onClick = { formatFilter = null }, label = { Text("All") })
            Formats.all.forEach { f ->
                FilterChip(selected = formatFilter == f, onClick = { formatFilter = f }, label = { Text(Formats.label(f)) })
            }
        }
        if (filtered.isEmpty()) {
            Text("No entries yet. Log your first Dr Pepper.", style = MaterialTheme.typography.bodyMedium)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { e ->
                    Card(
                        Modifier.fillMaxWidth().clickable { onEdit(e) }
                    ) {
                        Row(
                            Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${Formats.label(e.format)} · ${e.variant}" + if (e.quantity > 1) " ×${e.quantity}" else "",
                                    style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    buildString {
                                        append(e.date().toString())
                                        if (e.location.isNotBlank()) append(" · ${e.location}")
                                        if (e.rating > 0) append(" · ${"★".repeat(e.rating)}")
                                        if (e.priceCents > 0) append(" · $${"%.2f".format(e.priceCents / 100.0)}")
                                        if (e.notes.isNotBlank()) append(" · ${e.notes}")
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(onClick = { pendingDelete = e }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { e ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this entry?") },
            text = { Text("${Formats.label(e.format)} · ${e.variant} · ${e.date()}") },
            confirmButton = { TextButton(onClick = { onDelete(e.id); pendingDelete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Keep") } }
        )
    }
}