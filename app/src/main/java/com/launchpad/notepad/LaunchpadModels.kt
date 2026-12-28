package com.launchpad.notepad

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class LpTab(val label: String) { NOTES("Notes"), TODOS("To-Do's"), SHARED("Shared") }

data class LpNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val body: String,
    val shared: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val fontSizeSp: Int = 15,
    val fontKey: String = "sans"
)

data class LpTodo(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val done: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

object LpStore {
    private const val PREFS = "launchpad_data_prefs"
    private const val K_NOTES = "notes_json"
    private const val K_TODOS = "todos_json"
    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadNotes(c: Context): List<LpNote> = runCatching {
        val arr = JSONArray(p(c).getString(K_NOTES, "[]") ?: "[]")
        (0 until arr.length()).map { i -> arr.getJSONObject(i).let {
            LpNote(
                it.optString("id").ifBlank { UUID.randomUUID().toString() },
                it.optString("title"), it.optString("body"), it.optBoolean("shared", false),
                it.optLong("updatedAt", System.currentTimeMillis()),
                it.optBoolean("isBold", false), it.optBoolean("isItalic", false),
                it.optBoolean("isUnderline", false), it.optInt("fontSizeSp", 15).coerceIn(12, 28),
                it.optString("fontKey", "sans").ifBlank { "sans" }
            )
        } }
    }.getOrDefault(emptyList())

    fun saveNotes(c: Context, items: List<LpNote>) {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("id", it.id).put("title", it.title).put("body", it.body).put("shared", it.shared).put("updatedAt", it.updatedAt).put("isBold", it.isBold).put("isItalic", it.isItalic).put("isUnderline", it.isUnderline).put("fontSizeSp", it.fontSizeSp).put("fontKey", it.fontKey)) }
        p(c).edit().putString(K_NOTES, arr.toString()).apply()
    }

    fun loadTodos(c: Context): List<LpTodo> = runCatching {
        val arr = JSONArray(p(c).getString(K_TODOS, "[]") ?: "[]")
        (0 until arr.length()).map { i -> arr.getJSONObject(i).let { LpTodo(it.optString("id"), it.optString("text"), it.optBoolean("done"), it.optLong("updatedAt")) } }
    }.getOrDefault(emptyList())

    fun saveTodos(c: Context, items: List<LpTodo>) {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("id", it.id).put("text", it.text).put("done", it.done).put("updatedAt", it.updatedAt)) }
        p(c).edit().putString(K_TODOS, arr.toString()).apply()
    }
}
