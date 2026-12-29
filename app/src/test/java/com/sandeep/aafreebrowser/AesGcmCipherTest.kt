package com.sandeep.aafreebrowser.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class AesGcmCipherTest {

    private fun generateKey(): SecretKey {
        return KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    }

    @Test
    fun encryptsAndDecryptsRoundTrip() {
        val key = generateKey()
        val secret = """[{"title":"DuckDuckGo","url":"https://duckduckgo.com"}]"""
        val encrypted = AesGcmCipher.encrypt(secret, key)
        assertNotEquals(secret, encrypted)
        assertEquals(secret, AesGcmCipher.decrypt(encrypted, key))
    }

    @Test
    fun usesFreshRandomIvEveryTime() {
        val key = generateKey()
        val plaintext = "https://example.com/private"
        val first = AesGcmCipher.encrypt(plaintext, key)
        val second = AesGcmCipher.encrypt(plaintext, key)
        assertNotEquals(first, second)
        assertEquals(plaintext, AesGcmCipher.decrypt(first, key))
        assertEquals(plaintext, AesGcmCipher.decrypt(second, key))
    }

    @Test(expected = AEADBadTagException::class)
    fun detectsCiphertextTampering() {
        val key = generateKey()
        val encrypted = AesGcmCipher.encrypt("https://sensitive.example/token", key)
        val bytes = Base64.getDecoder().decode(encrypted)
        bytes[bytes.lastIndex] = (bytes[bytes.lastIndex].toInt() xor 0xFF).toByte()
        val tampered = Base64.getEncoder().encodeToString(bytes)
        AesGcmCipher.decrypt(tampered, key)
    }

    @Test(expected = AEADBadTagException::class)
    fun rejectsDecryptionWithWrongKey() {
        val keyA = generateKey()
        val keyB = generateKey()
        val encrypted = AesGcmCipher.encrypt("bookmark data", keyA)
        AesGcmCipher.decrypt(encrypted, keyB)
    }
}
