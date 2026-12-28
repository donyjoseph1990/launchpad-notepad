package com.launchpad.notepad

import android.content.Context
import androidx.compose.ui.graphics.Color

enum class LaunchpadTheme(val id: String, val label: String) {
    WARM_CREAM("warm_cream", "Warm Cream"),
    SAGE_MIST("sage_mist", "Sage Mist"),
    OCEAN_BREEZE("ocean_breeze", "Ocean Breeze"),
    LAVENDER_DUSK("lavender_dusk", "Lavender Dusk"),
    MIDNIGHT_DARK("midnight_dark", "Midnight Dark")
}

data class LpPalette(
    val bg: Color, val card: Color, val hero: Color, val accent: Color,
    val txt: Color, val sub: Color, val border: Color,
    val ok: Color, val err: Color, val isDark: Boolean
)

object ThemeStore {
    private const val PREFS = "launchpad_ui_prefs"
    private const val KEY = "theme_id"

    fun load(c: Context): LaunchpadTheme {
        val id = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return LaunchpadTheme.entries.firstOrNull { it.id == id } ?: LaunchpadTheme.WARM_CREAM
    }

    fun save(c: Context, t: LaunchpadTheme) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, t.id).apply()
    }

    fun palette(t: LaunchpadTheme): LpPalette = when (t) {
        LaunchpadTheme.WARM_CREAM -> LpPalette(Color(0xFFF7F3E8), Color(0xFFECE7D9), Color(0xFFF1E3CF), Color(0xFFD4942A), Color(0xFF1F1D18), Color(0xFF6B6559), Color(0xFFD5CEBE), Color(0xFF2E7D52), Color(0xFFB33939), false)
        LaunchpadTheme.SAGE_MIST -> LpPalette(Color(0xFFEEF4EE), Color(0xFFDFECE0), Color(0xFFD6E8D8), Color(0xFF2E7D52), Color(0xFF16241B), Color(0xFF526658), Color(0xFFC0D4C2), Color(0xFF256B45), Color(0xFFB33939), false)
        LaunchpadTheme.OCEAN_BREEZE -> LpPalette(Color(0xFFEDF3F8), Color(0xFFDEE9F2), Color(0xFFD4E3F0), Color(0xFF2469A8), Color(0xFF15202B), Color(0xFF516375), Color(0xFFBDD0E0), Color(0xFF2E7D52), Color(0xFFB33939), false)
        LaunchpadTheme.LAVENDER_DUSK -> LpPalette(Color(0xFFF4F0F8), Color(0xFFE7DFF0), Color(0xFFDFD4EC), Color(0xFF6E47B8), Color(0xFF20182B), Color(0xFF625673), Color(0xFFCCC0DA), Color(0xFF2E7D52), Color(0xFFB33939), false)
        LaunchpadTheme.MIDNIGHT_DARK -> LpPalette(Color(0xFF121316), Color(0xFF1D1F24), Color(0xFF25231F), Color(0xFFE5A93C), Color(0xFFF2EFE9), Color(0xFFA6A095), Color(0xFF32353E), Color(0xFF4CAF7D), Color(0xFFE06C75), true)
    }
}
