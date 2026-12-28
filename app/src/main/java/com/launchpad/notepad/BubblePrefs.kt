package com.launchpad.notepad

import android.content.Context

data class BubbleSettings(val sizeDp: Int = 52, val opacityPct: Int = 90, val snapEdge: Boolean = false)

object BubblePrefs {
    private const val K_SIZE = "bubble_size_dp"
    private const val K_ALPHA = "bubble_opacity_pct"
    private const val K_SNAP = "bubble_snap_edge"

    fun load(c: Context): BubbleSettings {
        val p = c.getSharedPreferences(LaunchpadOverlayService.PREFS, Context.MODE_PRIVATE)
        return BubbleSettings(
            sizeDp = p.getInt(K_SIZE, 52).coerceIn(40, 72),
            opacityPct = p.getInt(K_ALPHA, 90).coerceIn(40, 100),
            snapEdge = p.getBoolean(K_SNAP, false)
        )
    }

    fun save(c: Context, s: BubbleSettings) {
        c.getSharedPreferences(LaunchpadOverlayService.PREFS, Context.MODE_PRIVATE).edit()
            .putInt(K_SIZE, s.sizeDp.coerceIn(40, 72))
            .putInt(K_ALPHA, s.opacityPct.coerceIn(40, 100))
            .putBoolean(K_SNAP, s.snapEdge)
            .apply()
    }
}
