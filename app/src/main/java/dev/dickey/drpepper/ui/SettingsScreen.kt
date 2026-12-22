package dev.dickey.drpepper.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.dickey.drpepper.PepperViewModel
import dev.dickey.drpepper.data.AppSettings
import dev.dickey.drpepper.data.Exporter
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.ThemeMode

@Composable
fun SettingsScreen(
    vm: PepperViewModel,
    settings: AppSettings,
    entries: List<PepperEntry>,
    onImport: () -> Unit
) {
    val ctx = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }

    fun share(text: String, filename: String) {
        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, filename)
        }, "Share $filename"))
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.titleLarge)

        Text("Appearance", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(selected = settings.themeMode == mode,
                    onClick = { vm.setThemeMode(mode) },
                    label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Accents.forEach { (name, color) ->
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(color)
                        .then(if (settings.accent == name) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                        .clickable { vm.setAccent(name) }
                )
            }
        }

        Text("Data", style = MaterialTheme.typography.titleSmall)
        OutlinedButton(onClick = onImport) { Text("Import CSV") }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { share(Exporter.toJson(entries), "drpepper.json") }) { Text("Export JSON") }
            OutlinedButton(onClick = { share(Exporter.toCsv(entries), "drpepper.csv") }) { Text("Export CSV") }
        }
        OutlinedButton(onClick = { confirmClear = true }) { Text("Clear all data") }
        Spacer(Modifier.height(16.dp))
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all entries?") },
            text = { Text("This cannot be undone. Export first if you want a copy.") },
            confirmButton = { TextButton(onClick = { vm.clearAll(); confirmClear = false }) { Text("Clear") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Keep") } }
        )
    }
}