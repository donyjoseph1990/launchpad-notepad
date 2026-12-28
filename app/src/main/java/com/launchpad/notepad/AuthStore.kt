package com.launchpad.notepad

import android.content.Context
import android.util.Base64
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

data class LaunchpadUser(val name: String, val phone: String, val email: String, val syncCode: String, val createdAt: Long)

sealed class AuthResult {
    data class Success(val user: LaunchpadUser) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

object AuthStore {
    private const val PREFS = "launchpad_auth_prefs"
    private const val KEY_USERS = "users_json"
    private const val KEY_ACTIVE = "active_phone"
    private const val CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    private fun hash(pin: String, salt: ByteArray) = MessageDigest.getInstance("SHA-256").run { update(salt); digest(pin.toByteArray(Charsets.UTF_8)) }
    private fun normCode(raw: String) = raw.trim().uppercase().filter { it.isLetterOrDigit() || it == '-' }.let { if (it.length >= 4) it else generateSyncCode() }
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun load(c: Context) = runCatching { JSONObject(prefs(c).getString(KEY_USERS, "{}") ?: "{}") }.getOrElse { JSONObject() }
    private fun toUser(o: JSONObject, p: String) = LaunchpadUser(o.optString("name"), o.optString("phone", p), o.optString("email"), o.optString("syncCode"), o.optLong("createdAt"))

    fun generateSyncCode() = "LP-" + SecureRandom().let { r -> (1..6).map { CHARS[r.nextInt(CHARS.length)] }.joinToString("") }

    fun getCurrentUser(c: Context): LaunchpadUser? {
        val p = prefs(c).getString(KEY_ACTIVE, null) ?: return null
        return load(c).optJSONObject(p)?.let { toUser(it, p) }
    }

    fun register(c: Context, name: String, rawPhone: String, email: String, pin: String, code: String): AuthResult {
        val nm = name.trim(); val ph = rawPhone.filter { it.isDigit() }; val em = email.trim()
        if (nm.length < 2) return AuthResult.Error("Enter full name")
        if (ph.length < 8) return AuthResult.Error("Enter valid mobile number")
        if (!em.contains("@") || !em.contains(".")) return AuthResult.Error("Enter valid email")
        if (pin.length != 4 || pin.any { !it.isDigit() }) return AuthResult.Error("Set a 4-digit PIN")
        val users = load(c); if (users.has(ph)) return AuthResult.Error("Already registered. Use Login.")
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val o = JSONObject().put("name", nm).put("phone", ph).put("email", em)
            .put("pinSalt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .put("pinHash", Base64.encodeToString(hash(pin, salt), Base64.NO_WRAP))
            .put("syncCode", normCode(code)).put("createdAt", System.currentTimeMillis())
        prefs(c).edit().putString(KEY_USERS, users.put(ph, o).toString()).putString(KEY_ACTIVE, ph).apply()
        return AuthResult.Success(toUser(o, ph))
    }

    fun login(c: Context, rawPhone: String, pin: String): AuthResult {
        val ph = rawPhone.filter { it.isDigit() }
        if (ph.length < 8 || pin.length != 4) return AuthResult.Error("Check mobile number and PIN")
        val o = load(c).optJSONObject(ph) ?: return AuthResult.Error("Account not found. Register first.")
        val salt = Base64.decode(o.optString("pinSalt"), Base64.NO_WRAP)
        val saved = Base64.decode(o.optString("pinHash"), Base64.NO_WRAP)
        if (!MessageDigest.isEqual(saved, hash(pin, salt))) return AuthResult.Error("Wrong PIN")
        prefs(c).edit().putString(KEY_ACTIVE, ph).apply()
        return AuthResult.Success(toUser(o, ph))
    }

    fun updateSyncCode(c: Context, rawCode: String): LaunchpadUser? {
        val u = getCurrentUser(c) ?: return null
        val users = load(c); val o = users.optJSONObject(u.phone) ?: return null
        o.put("syncCode", normCode(rawCode)); users.put(u.phone, o)
        prefs(c).edit().putString(KEY_USERS, users.toString()).apply()
        return toUser(o, u.phone)
    }

    fun logout(c: Context) { prefs(c).edit().remove(KEY_ACTIVE).apply() }
    fun getInitials(name: String) = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.let { p ->
        when { p.size >= 2 -> "${p[0].first()}${p[1].first()}"; p.size == 1 -> p[0].take(2); else -> "LP" }.uppercase()
    }
}
