package com.carbrowser.app.security

import android.content.Context
import android.content.SharedPreferences

/**
 * Encrypted key-value store backed by Android Keystore + AES-256-GCM.
 * Fails safely instead of crashing if the Keystore is temporarily unavailable or invalidated,
 * and never silently writes sensitive data in plaintext.
 */
class SecurePrefs(context: Context, name: String) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)

    @Volatile
    var lastError: Throwable? = null
        private set

    fun putString(key: String, value: String): Boolean {
        return try {
            val masterKey = KeystoreManager.getOrCreateMasterKey()
            val encrypted = ENCRYPTED_PREFIX + AesGcmCipher.encrypt(value, masterKey)
            prefs.edit().putString(key, encrypted).apply()
            lastError = null
            true
        } catch (t: Throwable) {
            // Never fall back to plaintext; record error so UI can notify gracefully without crashing
            lastError = t
            false
        }
    }

    fun getString(key: String): String? {
        val raw = prefs.getString(key, null) ?: return null
        if (!raw.startsWith(ENCRYPTED_PREFIX)) {
            putString(key, raw)
            return raw
        }
        val payload = raw.removePrefix(ENCRYPTED_PREFIX)
        return try {
            val masterKey = KeystoreManager.getOrCreateMasterKey()
            val decrypted = AesGcmCipher.decrypt(payload, masterKey)
            lastError = null
            decrypted
        } catch (t: Throwable) {
            // Tampered or invalidated ciphertext fails closed as null
            lastError = t
            null
        }
    }

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        lastError = null
    }

    companion object {
        private const val ENCRYPTED_PREFIX = "enc:v1:"
    }
}
