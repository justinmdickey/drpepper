package dev.dickey.drpepper.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.background
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
 * Two states, so Save is never buried:
 * 1. Input — paste CSV or pick a file, then Parse.
 * 2. Preview — the parsed rows with checkboxes and a fixed Save bar at the bottom.
 * Duplicates against existing entries are skipped and counted.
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
    // True once parsed: switches to preview mode. Gate on this, not on
    // drafts.isEmpty(), or a file with only duplicates/bad rows silently
    // stays on the input screen with no feedback.
    var parsed by remember { mutableStateOf(false) }
    var drafts by remember { mutableStateOf<List<EntryDraft>>(emptyList()) }
    var selected by remember { mutableStateOf<List<Boolean>>(emptyList()) }
    var summary by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }

    fun parse(csv: String) {
        val result = CsvParser.parse(csv, existing)
        parsed = true
        drafts = result.drafts
        selected = List(result.drafts.size) { true }
        summary = buildString {
            append("${result.drafts.size} new")
            if (result.duplicates > 0) append(" · ${result.duplicates} duplicate${if (result.duplicates > 1) "s" else ""} skipped")
            if (result.skipped > 0) append(" · ${result.skipped} bad row${if (result.skipped > 1) "s" else ""} skipped")
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
            }.onSuccess { text = it; parse(it) }
        }
    }

    LaunchedEffect(saved) {
        if (saved) {
            // Brief confirmation, then back to Settings where Import lives.
            onBack()
        }
    }
    if (saved) return

    if (!parsed) {
        Surface(color = FizzBg, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().background(FizzBg).padding(16.dp)
                .verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBack) { Text("Back", color = FizzMuted) }
                    Text("Import CSV", color = FizzText, style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    "Same format as Export: date, location, format, variant, size, quantity, rating, price, notes. Duplicates are skipped.",
                    color = FizzMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { picker.launch(arrayOf("text/*", "*/*")) }) { Text("Choose file", color = FizzText) }
                    Button(onClick = { if (text.isNotBlank()) parse(text) }, enabled = text.isNotBlank()) { Text("Parse", color = FizzText) }
                }
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    label = { Text("Or paste CSV", color = FizzMuted) }, minLines = 8,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                )
            }
        }
        return
    }

    // Preview mode: list scrolls, the Save bar stays fixed at the bottom.
    Surface(color = FizzBg, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().background(FizzBg).padding(16.dp)) {
            Text("Preview — $summary", color = FizzText, style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { parsed = false; drafts = emptyList(); selected = emptyList() }) { Text("Back to paste", color = FizzMuted) }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(drafts) { i, d ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = selected.getOrElse(i) { true },
                        onCheckedChange = {
                            selected = selected.mapIndexed { j, b -> if (j == i) !b else b }
                        }
                    )
                    Column(Modifier.weight(1f)) {
                        Text("${Formats.label(d.format)} · ${d.variant}" + if (d.quantity > 1) " ×${d.quantity}" else "",
                            color = FizzText, style = MaterialTheme.typography.bodyMedium)
                        Text(listOfNotNull(
                            "${d.date}",
                            d.location.takeIf { it.isNotBlank() },
                            d.notes.takeIf { it.isNotBlank() }
                        ).joinToString(" · "), color = FizzMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Button(
            enabled = selected.any { it },
            onClick = {
                val chosen = drafts.filterIndexed { i, _ -> selected.getOrElse(i) { true } }
                if (chosen.isNotEmpty()) {
                    onSave(chosen)
                    saved = true
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) { Text("Save ${selected.count { it }} entries", color = FizzText) }
        }
    }
}