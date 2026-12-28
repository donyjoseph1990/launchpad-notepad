package com.launchpad.notepad

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object CryptoHelper {
    private fun key(code: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(code.trim().uppercase().toCharArray(), salt, 10000, 256)
        val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(raw, "AES")
    }

    fun encrypt(text: String, code: String): String {
        val rng = SecureRandom()
        val s = ByteArray(16).also(rng::nextBytes)
        val iv = ByteArray(12).also(rng::nextBytes)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key(code, s), GCMParameterSpec(128, iv))
        val out = listOf(s, iv, c.doFinal(text.toByteArray()))
        return out.joinToString(":") { Base64.encodeToString(it, Base64.NO_WRAP) }
    }

    fun decrypt(payload: String, code: String): String? = runCatching {
        val parts = payload.split(":")
        if (parts.size != 3) return null
        val (s, iv, enc) = parts.map { Base64.decode(it, Base64.NO_WRAP) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(code, s), GCMParameterSpec(128, iv))
        String(c.doFinal(enc))
    }.getOrNull()
}
