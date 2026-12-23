package dev.dickey.drpepper.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import dev.dickey.drpepper.BuildConfig
import dev.dickey.drpepper.PepperApp
import dev.dickey.drpepper.data.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Checks GitHub Releases once when the app opens. If a newer version exists,
 * shows a bar; tapping it downloads the APK and opens Android's install prompt
 * (Android asks once to allow installing from this app).
 */
@Composable
fun UpdateBanner(app: PepperApp, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<dev.dickey.drpepper.data.GhRelease?>(null) }
    var downloading by remember { mutableStateOf(false) }

    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
        val release = update
        if (release != null) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Update ${release.tag_name} is out",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TextButton(
                        onClick = {
                            val asset = release.assets.firstOrNull { it.name.endsWith(".apk") } ?: return@TextButton
                            downloading = true
                            scope.launch {
                                val target = java.io.File(ctx.cacheDir, "updates/${asset.name}")
                                val ok = app.container.updateChecker.download(asset.browser_download_url, target)
                                downloading = false
                                if (ok) {
                                    val uri = FileProvider.getUriForFile(ctx, "${BuildConfig.APPLICATION_ID}.fileprovider", target)
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, "application/vnd.android.package-archive")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    })
                                }
                            }
                        },
                        enabled = !downloading
                    ) { Text(if (downloading) "Downloading…" else "Install") }
                }
            }
        }
        content()
    }

    LaunchedEffect(Unit) {
        val latest = app.container.updateChecker.check() ?: return@LaunchedEffect
        if (UpdateChecker.isNewer(latest.tag_name, BuildConfig.VERSION_NAME)) {
            update = latest
        }
    }
}