package com.launchpad.notepad

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class SyncConfig(val endpointUrl: String, val enabled: Boolean)

sealed class SyncTestResult {
    data class Ok(val message: String) : SyncTestResult()
    data class Failed(val message: String) : SyncTestResult()
}

object CloudSyncClient {
    private const val PREFS = "launchpad_sync_prefs"
    private const val KEY_URL = "endpoint_url"
    private const val KEY_ON = "sync_enabled"

    fun getConfig(context: Context): SyncConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return SyncConfig(p.getString(KEY_URL, "") ?: "", p.getBoolean(KEY_ON, false))
    }

    fun saveConfig(context: Context, endpointUrl: String, enabled: Boolean) {
        val clean = endpointUrl.trim().trimEnd('/')
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_URL, clean)
            .putBoolean(KEY_ON, enabled && clean.startsWith("https://"))
            .apply()
    }

    suspend fun testConnection(endpointUrl: String, syncCode: String): SyncTestResult =
        withContext(Dispatchers.IO) {
            val base = endpointUrl.trim().trimEnd('/')
            if (!base.startsWith("https://")) return@withContext SyncTestResult.Failed("Use https:// URL")
            var conn: HttpURLConnection? = null
            try {
                val q = URLEncoder.encode(syncCode.trim(), "UTF-8")
                conn = (URL("$base/ping?code=$q").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 7000; readTimeout = 7000
                    setRequestProperty("User-Agent", "Launchpad/${BuildConfig.VERSION_NAME}")
                }
                val rc = conn.responseCode
                if (rc in 200..299) SyncTestResult.Ok("Connected (HTTP $rc)")
                else SyncTestResult.Failed("HTTP $rc")
            } catch (e: Exception) {
                SyncTestResult.Failed(e.message ?: "Connection failed")
            } finally { conn?.disconnect() }
        }
}
