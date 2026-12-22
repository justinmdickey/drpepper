package dev.dickey.drpepper.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.dickey.drpepper.data.CsvParser
import dev.dickey.drpepper.data.EntryDraft
import dev.dickey.drpepper.data.Formats
import dev.dickey.drpepper.data.PepperEntry

/**
 * Import in the same CSV format as Export. Reached from Settings, not the main nav.
 * Always previews first: duplicates are dropped and counted, bad rows are skipped,
 * and nothing is saved until you confirm the checked rows.
 */
@Composable
fun CsvImportScreen(
    existing: List<PepperEntry>,
    onSave: (List<EntryDraft>) -> Unit,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    val drafts = remember { mutableStateListOf<EntryDraft>() }
    val selected = remember { mutableStateListOf<Boolean>() }

    fun preview(csv: String) {
        val result = CsvParser.parse(csv, existing)
        drafts.clear(); drafts.addAll(result.drafts)
        selected.clear(); selected.addAll(List(result.drafts.size) { true })
        status = buildString {
            append("${result.drafts.size} new")
            if (result.duplicates > 0) append(" · ${result.duplicates} duplicate${if (result.duplicates > 1) "s" else ""} skipped")
            if (result.skipped > 0) append(" · ${result.skipped} bad row${if (result.skipped > 1) "s" else ""} skipped")
            if (result.drafts.isEmpty()) append(" — nothing to save")
        }
    }

    // OpenDocument grants read permission and shows CSV files most pickers hide.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
            }.onSuccess { text = it; preview(it) }
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("Import CSV", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            "Same format as Export: date, location, format, variant, size, quantity, rating, price, notes. Duplicates are skipped.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { picker.launch(arrayOf("text/*", "*/*")) }) { Text("Choose file") }
            Button(onClick = { if (text.isNotBlank()) preview(text) }) { Text("Preview pasted") }
        }
        OutlinedTextField(
            value = text, onValueChange = { text = it },
            label = { Text("Or paste CSV") }, minLines = 5,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        )
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
        if (drafts.isNotEmpty()) {
            Button(
                onClick = {
                    onSave(drafts.filterIndexed { i, _ -> selected.getOrElse(i) { true } })
                    drafts.clear(); selected.clear(); text = ""; status = "Saved."
                },
                modifier = Modifier.padding(top = 12.dp)
            ) { Text("Save ${selected.count { it }}") }
        }
        // weight(1f) gives the list a bounded height; without it the list crashes.
        if (drafts.isNotEmpty()) {
            LazyColumn(
                Modifier.weight(1f).padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(drafts) { i, d ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = selected.getOrElse(i) { true },
                            onCheckedChange = { selected[i] = it })
                        Column(Modifier.weight(1f)) {
                            Text("${Formats.label(d.format)} · ${d.variant}" + if (d.quantity > 1) " ×${d.quantity}" else "",
                                style = MaterialTheme.typography.bodyMedium)
                            Text("${d.date}" + if (d.location.isNotBlank()) " · ${d.location}" else "" +
                                if (d.rating > 0) " · ${"★".repeat(d.rating)}" else "" +
                                if (d.notes.isNotBlank()) " · ${d.notes}" else "",
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}