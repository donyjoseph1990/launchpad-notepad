package com.launchpad.notepad

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TodoMetaStore {
    private const val PREFS = "launchpad_todo_meta"
    private const val K_TITLE = "todo_list_title"
    private const val K_REM = "todo_reminder_at"
    private val PREFIX = Regex("""^(?:(?:[-•*◦·]|[[ xX]?]|[☐☑✓○]|\d+[.)])\s+)+""")

    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getListTitle(c: Context): String =
        p(c).getString(K_TITLE, "To-Do's")?.takeIf { it.isNotBlank() } ?: "To-Do's"

    fun saveListTitle(c: Context, title: String) {
        val clean = title.trim().ifBlank { "To-Do's" }
        p(c).edit().putString(K_TITLE, clean).apply()
    }

    fun getReminderAt(c: Context): Long = p(c).getLong(K_REM, 0L)
    fun saveReminderAt(c: Context, ms: Long) { p(c).edit().putLong(K_REM, ms).apply() }

    fun splitPastedList(raw: String): List<String> =
        raw.split(Regex("""\r?\n|\r"""))
            .map { it.trim().replace(PREFIX, "").trim() }
            .filter { it.isNotEmpty() }

    fun formatReminder(ms: Long): String {
        if (ms <= 0L) return ""
        return SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault()).format(Date(ms))
    }
}
