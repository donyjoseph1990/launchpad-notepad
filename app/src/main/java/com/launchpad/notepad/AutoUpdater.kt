package com.launchpad.notepad

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class UpdateInfo(val versionName: String, val versionCode: Int, val apkUrl: String, val sizeLabel: String)
data class UpdateState(val progress: Int = 0, val statusText: String = "Starting...")
sealed class UpdateOutcome {
    data object InstallerLaunched : UpdateOutcome()
    data class PermissionRequired(val apkFile: File) : UpdateOutcome()
    data class Failed(val message: String) : UpdateOutcome()
}

object AutoUpdater {
    private const val RELEASE_API = "https://api.github.com/repos/donyjoseph1990/launchpad-notepad/releases/latest"
    private const val APK_NAME = "launchpad_update.apk"
    private const val STALL_MS = 45_000L
    @Volatile private var activeId = -1L

    private fun mb(b: Long) = String.format(Locale.US, "%.1f MB", b / 1048576.0)
    fun canInstallPackages(c: Context) = c.packageManager.canRequestPackageInstalls()
    fun openInstallPermissionSettings(c: Context) = c.startActivity(
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
    fun openInBrowser(c: Context, url: String) = c.startActivity(
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
    fun cancelActive(c: Context) {
        if (activeId != -1L) {
            (c.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(activeId)
            activeId = -1L
        }
    }

    suspend fun checkForUpdate(): UpdateInfo? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Launchpad/${BuildConfig.VERSION_NAME}")
                connectTimeout = 8000; readTimeout = 8000
            }
            if (conn.responseCode != 200) return@withContext null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val tag = json.optString("tag_name", "")
            val code = tag.substringAfterLast(".").toIntOrNull() ?: return@withContext null
            if (code <= BuildConfig.VERSION_CODE) return@withContext null
            val assets = json.optJSONArray("assets") ?: return@withContext null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name").endsWith(".apk")) {
                    val url = a.optString("browser_download_url")
                    val sz = a.optLong("size", 0L).let { if (it > 0L) mb(it) else "" }
                    if (url.isNotEmpty()) return@withContext UpdateInfo(tag, code, url, sz)
                }
            }
            null
        } catch (_: Exception) { null } finally { conn?.disconnect() }
    }

    private fun resolveFinalUrl(raw: String): String {
        var cur = raw
        repeat(5) {
            var c: HttpURLConnection? = null
            try {
                c = (URL(cur).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false; requestMethod = "HEAD"
                    setRequestProperty("User-Agent", "Launchpad/${BuildConfig.VERSION_NAME}")
                    connectTimeout = 8000; readTimeout = 8000
                }
                val rc = c.responseCode
                if (rc in 301..308) {
                    val loc = c.getHeaderField("Location") ?: return raw
                    cur = URL(URL(cur), loc).toString()
                } else return if (rc in 200..299) cur else raw
            } catch (_: Exception) { return raw } finally { c?.disconnect() }
        }
        return raw
    }

    fun launchInstaller(c: Context, apk: File): UpdateOutcome {
        if (!apk.exists()) return UpdateOutcome.Failed("APK file not found.")
        if (!canInstallPackages(c)) return UpdateOutcome.PermissionRequired(apk)
        return try {
            val uri = FileProvider.getUriForFile(c, "${c.packageName}.fileprovider", apk)
            val i = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            c.startActivity(i)
            UpdateOutcome.InstallerLaunched
        } catch (e: Exception) { UpdateOutcome.Failed("Installer failed: ${e.message ?: "error"}") }
    }

    suspend fun downloadAndInstall(c: Context, apkUrl: String, onState: (UpdateState) -> Unit): UpdateOutcome = withContext(Dispatchers.IO) {
        val dm = c.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        var id = -1L
        try {
            val dir = c.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return@withContext UpdateOutcome.Failed("Storage unavailable")
            val out = File(dir, APK_NAME).also { if (it.exists()) it.delete() }
            withContext(Dispatchers.Main) { onState(UpdateState(0, "Connecting...")) }
            val req = DownloadManager.Request(Uri.parse(resolveFinalUrl(apkUrl)))
                .setTitle("Launchpad Update").setDescription("Downloading APK...")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(c, Environment.DIRECTORY_DOWNLOADS, APK_NAME)
                .setAllowedNetworkTypes(DownloadManager.Request.NETWORK_WIFI or DownloadManager.Request.NETWORK_MOBILE)
                .setAllowedOverMetered(true).setAllowedOverRoaming(true)
            id = dm.enqueue(req); activeId = id
            var lastBytes = 0L; var lastMs = System.currentTimeMillis()
            while (true) {
                val cur = dm.query(DownloadManager.Query().setFilterById(id))
                if (cur == null || !cur.moveToFirst()) { cur?.close(); activeId = -1L; return@withContext UpdateOutcome.Failed("Cancelled") }
                var err: String? = null; var ok = false
                cur.use {
                    val st = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    val rs = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                    val dl = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                    val tot = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    if (dl > lastBytes) { lastBytes = dl; lastMs = System.currentTimeMillis() }
                    val pct = if (tot > 0) ((dl * 100L) / tot).toInt().coerceIn(0, 100) else 0
                    val sz = if (tot > 0) "${mb(dl)} / ${mb(tot)} ($pct%)" else mb(dl)
                    when (st) {
                        DownloadManager.STATUS_PENDING -> withContext(Dispatchers.Main) { onState(UpdateState(pct, "Queued...")) }
                        DownloadManager.STATUS_RUNNING -> withContext(Dispatchers.Main) { onState(UpdateState(pct, "Downloading $sz")) }
                        DownloadManager.STATUS_PAUSED -> withContext(Dispatchers.Main) { onState(UpdateState(pct, if (rs == DownloadManager.PAUSED_WAITING_FOR_NETWORK) "Waiting for internet..." else "Paused/retrying...")) }
                        DownloadManager.STATUS_SUCCESSFUL -> ok = true
                        DownloadManager.STATUS_FAILED -> err = "Failed (code $rs). Use Browser."
                    }
                    if (!ok && err == null && System.currentTimeMillis() - lastMs > STALL_MS) err = "Stalled. Tap Browser."
                }
                if (ok) {
                    activeId = -1L
                    return@withContext withContext(Dispatchers.Main) { onState(UpdateState(100, "Opening installer...")); launchInstaller(c, out) }
                }
                err?.let { msg -> dm.remove(id); activeId = -1L; return@withContext UpdateOutcome.Failed(msg) }
                delay(600)
            }
            @Suppress("UNREACHABLE_CODE") UpdateOutcome.Failed("Unexpected end")
        } catch (ce: CancellationException) {
            if (id != -1L) dm.remove(id); activeId = -1L; throw ce
        } catch (e: Exception) {
            if (id != -1L) dm.remove(id); activeId = -1L; UpdateOutcome.Failed(e.message ?: "Download error")
        }
    }
}
