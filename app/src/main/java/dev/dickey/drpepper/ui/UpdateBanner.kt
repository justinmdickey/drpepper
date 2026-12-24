package dev.dickey.drpepper.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import dev.dickey.drpepper.BuildConfig
import dev.dickey.drpepper.PepperApp
import dev.dickey.drpepper.data.GhRelease
import dev.dickey.drpepper.data.UpdateChecker
import kotlinx.coroutines.launch

/**
 * Downloads the release APK and opens Android's install prompt
 * (Android asks once to allow installing from this app).
 * Returns true when the download succeeded and the installer was launched.
 * Shared by UpdateBanner and the Settings "Check for updates" row.
 */
suspend fun downloadAndInstallApk(
    ctx: android.content.Context,
    checker: UpdateChecker,
    release: GhRelease
): Boolean {
    val asset = release.assets.firstOrNull { it.name.endsWith(".apk") } ?: return false
    val target = java.io.File(ctx.cacheDir, "updates/${asset.name}")
    val ok = checker.download(asset.browser_download_url, target)
    if (ok) {
        val uri = FileProvider.getUriForFile(ctx, "${BuildConfig.APPLICATION_ID}.fileprovider", target)
        ctx.startActivity(Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
    return ok
}

/** Browser fallback when the in-app download fails. */
fun openReleasePage(ctx: android.content.Context) {
    ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/justinmdickey/drpepper/releases/latest"))
        .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
}

/**
 * Checks GitHub Releases once when the app opens. If a newer version exists,
 * shows a bar in the palette; tapping it downloads the APK and opens the installer.
 */
@Composable
fun UpdateBanner(app: PepperApp, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<GhRelease?>(null) }
    var installing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        val release = update
        if (release != null) {
            Row(
                Modifier.fillMaxWidth()
                    .statusBarsPadding()
                    .background(FizzRed.copy(alpha = 0.15f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (failed) "Download failed. Retry, or open the release page."
                    else "Update ${release.tag_name} is out",
                    modifier = Modifier.weight(1f),
                    fontSize = 13.sp, color = FizzText
                )
                if (failed) {
                    TextButton(
                        onClick = { openReleasePage(ctx) },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
                    ) { Text("Releases", color = FizzRed, fontWeight = FontWeight.Bold) }
                }
                TextButton(
                    onClick = {
                        installing = true
                        failed = false
                        scope.launch {
                            failed = !downloadAndInstallApk(ctx, app.container.updateChecker, release)
                            installing = false
                        }
                    },
                    enabled = !installing
                ) {
                    Text(
                        when {
                            installing -> "Downloading…"
                            failed -> "Retry"
                            else -> "Install"
                        },
                        color = FizzRed, fontWeight = FontWeight.Bold
                    )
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