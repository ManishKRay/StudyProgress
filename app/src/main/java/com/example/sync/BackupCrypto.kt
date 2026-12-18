package com.example.sync

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * AES-256-GCM authenticated encryption for Google Drive & local encrypted backups.
 * Format: "REV147ENC:" + base64(salt[16] + iv[12] + ciphertext_with_tag)
 */
@OptIn(ExperimentalEncodingApi::class)
object BackupCrypto {
    private const val PREFIX = "REV147ENC:"
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val ITERATIONS = 30_000

    fun isEncrypted(payload: String): Boolean = payload.startsWith(PREFIX)

    fun encrypt(plainText: String, passphrase: String): String {
        val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(salt.size + iv.size + encrypted.size)
        System.arraycopy(salt, 0, combined, 0, salt.size)
        System.arraycopy(iv, 0, combined, salt.size, iv.size)
        System.arraycopy(encrypted, 0, combined, salt.size + iv.size, encrypted.size)
        return PREFIX + Base64.encode(combined)
    }

    fun decrypt(payload: String, passphrase: String): String {
        if (!isEncrypted(payload)) return payload
        val raw = Base64.decode(payload.removePrefix(PREFIX))
        require(raw.size > SALT_LEN + IV_LEN) { "Corrupted encrypted backup" }
        val salt = raw.copyOfRange(0, SALT_LEN)
        val iv = raw.copyOfRange(SALT_LEN, SALT_LEN + IV_LEN)
        val cipherText = raw.copyOfRange(SALT_LEN + IV_LEN, raw.size)
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plainBytes = cipher.doFinal(cipherText)
        return String(plainBytes, Charsets.UTF_8)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val effectivePass = passphrase.ifBlank { "revise147-device-sync-key" }
        val spec = PBEKeySpec(effectivePass.toCharArray(), salt, ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}
