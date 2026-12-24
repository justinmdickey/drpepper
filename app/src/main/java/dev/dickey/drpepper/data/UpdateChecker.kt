package dev.dickey.drpepper.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

@Serializable
data class GhRelease(val tag_name: String = "", val assets: List<GhAsset> = emptyList())

@Serializable
data class GhAsset(val name: String = "", val browser_download_url: String = "")

/**
 * Checks GitHub Releases (no account needed, unauthenticated API is fine at this scale).
 * Compares plain versions like "1.0.6" vs the installed BuildConfig.VERSION_NAME.
 */
class UpdateChecker(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        const val REPO = "justinmdickey/drpepper"

        fun isNewer(remote: String, installed: String): Boolean {
            val r = remote.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
            val i = installed.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
            for (k in 0 until maxOf(r.size, i.size)) {
                val a = r.getOrElse(k) { 0 }
                val b = i.getOrElse(k) { 0 }
                if (a > b) return true
                if (a < b) return false
            }
            return false
        }
    }

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun check(): GhRelease? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://api.github.com/repos/$REPO/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .get().build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                json.decodeFromString<GhRelease>(resp.body?.string().orEmpty())
            }
        }.getOrNull()
    }

    suspend fun download(url: String, target: java.io.File): Boolean = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            target.parentFile?.mkdirs()
            val req = Request.Builder().url(url).build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching false
                val input = resp.body?.byteStream() ?: return@runCatching false
                input.use { stream ->
                    val out = target.outputStream()
                    out.use { sink -> stream.copyTo(sink) }
                }
            }
            true
        }.getOrDefault(false).also { ok ->
            if (!ok) runCatching { target.delete() } // no half-downloaded APK left behind
        }
    }
}
