package com.sandeep.aafreebrowser.security

import android.content.Context
import android.content.SharedPreferences

/**
 * Encrypted key-value store backed by Android Keystore + AES-256-GCM.
 * Protects bookmarks, browsing history, custom ad-block rules, and allowlisted domains
 * against offline tampering and plaintext extraction.
 */
class SecurePrefs(context: Context, name: String) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)

    fun putString(key: String, value: String) {
        val encrypted = runCatching {
            val masterKey = KeystoreManager.getOrCreateMasterKey()
            ENCRYPTED_PREFIX + AesGcmCipher.encrypt(value, masterKey)
        }.getOrElse {
            // Never silently write plaintext if Keystore throws during encryption
            throw SecurityException("Failed to encrypt local browser data", it)
        }
        prefs.edit().putString(key, encrypted).apply()
    }

    fun getString(key: String): String? {
        val raw = prefs.getString(key, null) ?: return null
        if (!raw.startsWith(ENCRYPTED_PREFIX)) {
            // One-time transparent upgrade for any legacy plaintext value
            return raw.also { putString(key, it) }
        }
        val payload = raw.removePrefix(ENCRYPTED_PREFIX)
        return runCatching {
            val masterKey = KeystoreManager.getOrCreateMasterKey()
            AesGcmCipher.decrypt(payload, masterKey)
        }.getOrNull() // Tampered or invalidated ciphertext fails closed as null
    }

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    companion object {
        private const val ENCRYPTED_PREFIX = "enc:v1:"
    }
}
