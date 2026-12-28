package com.launchpad.notepad

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object QuickActionsStore {
    private const val PREFS = "launchpad_quick_prefs"
    private const val K_LOCKED = "todo_locked"
    private const val K_PHOTOS = "todo_photos_json"
    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isLocked(c: Context): Boolean = p(c).getBoolean(K_LOCKED, false)
    fun setLocked(c: Context, v: Boolean) { p(c).edit().putBoolean(K_LOCKED, v).apply() }

    fun loadPhotos(c: Context): List<String> = runCatching {
        val arr = JSONArray(p(c).getString(K_PHOTOS, "[]") ?: "[]")
        (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf { it.isNotBlank() && File(it).exists() } }
    }.getOrDefault(emptyList())

    private fun savePhotos(c: Context, list: List<String>) {
        p(c).edit().putString(K_PHOTOS, JSONArray(list).toString()).apply()
    }

    fun savePhotoFromUri(c: Context, uri: Uri): String? = runCatching {
        val dir = File(c.filesDir, "lp_photos").apply { mkdirs() }
        val out = File(dir, "lp_${UUID.randomUUID()}.jpg")
        c.contentResolver.openInputStream(uri)?.use { input -> FileOutputStream(out).use { input.copyTo(it) } } ?: return null
        savePhotos(c, listOf(out.absolutePath) + loadPhotos(c))
        out.absolutePath
    }.getOrNull()

    fun deletePhoto(c: Context, path: String) {
        runCatching { File(path).delete() }
        savePhotos(c, loadPhotos(c).filterNot { it == path })
    }

    fun decodeThumb(path: String, maxPx: Int = 360): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxPx || bounds.outHeight / sample > maxPx) sample *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()

    fun formatTodoText(title: String, items: List<LpTodo>): String {
        val head = title.ifBlank { "To-Do's" }
        val lines = items.sortedBy { it.done }.map { (if (it.done) "✓ " else "☐ ") + it.text }
        return (listOf(head) + lines).joinToString("\n")
    }
}
