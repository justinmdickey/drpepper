package dev.dickey.drpepper.ui

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dickey.drpepper.BuildConfig
import dev.dickey.drpepper.PepperViewModel
import dev.dickey.drpepper.data.Exporter
import dev.dickey.drpepper.data.PepperEntry

@Composable
fun SettingsScreen(
    vm: PepperViewModel,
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
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        FizzCard(Modifier.padding(top = 4.dp)) {
            SetRow("📥", "Import CSV", "paste or file", onImport)
            SetRow("📤", "Export CSV", "share") { share(Exporter.toCsv(entries), "drpepper.csv") }
            SetRow("📤", "Export JSON", "share") { share(Exporter.toJson(entries), "drpepper.json") }
        }
        FizzCard {
            SetRow("🗑️", "Clear all data", null) { confirmClear = true }
        }
        Spacer(Modifier.weight(1f))
        Text(
            "${entries.size} Dr Peppers and counting · v${BuildConfig.VERSION_NAME}",
            Modifier.fillMaxWidth().padding(bottom = 140.dp),
            fontSize = 11.sp, color = FizzMuted, textAlign = TextAlign.Center
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = FizzPanel,
            title = { Text("Clear all entries?", color = FizzText) },
            text = { Text("This cannot be undone. Export first if you want a copy.", color = FizzMuted) },
            confirmButton = { TextButton(onClick = { vm.clearAll(); confirmClear = false }) { Text("Clear", color = FizzRed) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Keep", color = FizzMuted) } }
        )
    }
}

@Composable
private fun SetRow(emoji: String, title: String, sub: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 18.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = FizzText)
            if (sub != null) Text(sub, fontSize = 12.sp, color = FizzMuted)
        }
        Text("›", fontSize = 18.sp, color = FizzMuted)
    }
}