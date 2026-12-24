package dev.dickey.drpepper.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dickey.drpepper.BuildConfig
import dev.dickey.drpepper.PepperApp
import dev.dickey.drpepper.PepperViewModel
import dev.dickey.drpepper.data.Exporter
import dev.dickey.drpepper.data.GhRelease
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.UpdateChecker
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    app: PepperApp,
    vm: PepperViewModel,
    entries: List<PepperEntry>,
    onImport: () -> Unit,
    onClose: () -> Unit
) {
    val ctx = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }

    // Update state: check once on open, plus on demand from the row.
    val scope = rememberCoroutineScope()
    var updateState by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
    fun checkForUpdates() {
        updateState = UpdateState.Checking
        scope.launch {
            val latest = app.container.updateChecker.check()
            updateState = when {
                latest == null -> UpdateState.Error
                UpdateChecker.isNewer(latest.tag_name, BuildConfig.VERSION_NAME) -> UpdateState.Available(latest)
                else -> UpdateState.UpToDate
            }
        }
    }
    LaunchedEffect(Unit) { checkForUpdates() }

    fun share(text: String, filename: String) {
        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, filename)
        }, "Share $filename"))
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Settings", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onClose) {
                Text("Close", color = FizzRed, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        FizzCard {
            UpdateRow(app, state = updateState, onCheck = { checkForUpdates() })
        }
        FizzCard(Modifier.padding(top = 0.dp)) {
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
            Modifier.fillMaxWidth().padding(bottom = 24.dp),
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

/** Result of an update check, shown in the Settings "Check for updates" row. */
private sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data object Error : UpdateState
    data class Available(val release: GhRelease) : UpdateState
}

@Composable
private fun UpdateRow(app: PepperApp, state: UpdateState, onCheck: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var installing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("🔄", fontSize = 18.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Check for updates", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = FizzText)
            Text(
                when {
                    failed -> "Download failed — retry, or open the release page"
                    state == UpdateState.Idle || state == UpdateState.Checking -> "Checking…"
                    state == UpdateState.UpToDate -> "Up to date (v${BuildConfig.VERSION_NAME})"
                    state == UpdateState.Error -> "Couldn't reach GitHub"
                    else -> "${(state as UpdateState.Available).release.tag_name} available"
                },
                fontSize = 12.sp, color = if (failed) FizzRed else FizzMuted
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (failed) {
                TextButton(
                    onClick = { openReleasePage(ctx) },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
                ) { Text("Releases", color = FizzRed, fontWeight = FontWeight.Bold) }
            }
            when {
                state is UpdateState.Available -> TextButton(
                    onClick = {
                        installing = true
                        failed = false
                        scope.launch {
                            failed = !downloadAndInstallApk(ctx, app.container.updateChecker, state.release)
                            installing = false
                        }
                    },
                    enabled = !installing
                ) { Text(if (installing) "Downloading…" else if (failed) "Retry" else "Install", color = FizzRed, fontWeight = FontWeight.Bold) }
                else -> TextButton(onClick = onCheck, enabled = state != UpdateState.Checking) {
                    Text("Check", color = FizzRed, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}