package com.launchpad.notepad

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val enabled = context.getSharedPreferences(
            LaunchpadOverlayService.PREFS,
            Context.MODE_PRIVATE
        ).getBoolean(LaunchpadOverlayService.KEY_ENABLED, false)

        if (enabled && Settings.canDrawOverlays(context)) {
            try {
                context.startForegroundService(
                    Intent(context, LaunchpadOverlayService::class.java)
                )
            } catch (_: Exception) {
            }
        }
    }
}
