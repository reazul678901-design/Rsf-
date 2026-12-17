package com.example.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecureCredentialStore(context: Context) {
    private val prefs = context.getSharedPreferences("arfin_secure_vault", Context.MODE_PRIVATE)

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun putSecret(key: String, value: String): Boolean {
        return try {
            if (value.isBlank()) {
                prefs.edit().remove(key).commit()
                return true
            }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + encrypted.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
            val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
            prefs.edit().putString(key, encoded).commit()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to store encrypted secret for $key", e)
            false
        }
    }

    fun getSecret(key: String): String {
        val encoded = prefs.getString(key, null) ?: return ""
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            val ivLen = combined[0].toInt()
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val cipherText = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decrypt secret for $key", e)
            ""
        }
    }

    fun hasSecret(key: String): Boolean = !prefs.getString(key, null).isNullOrBlank()

    fun setGuardianPin(pin: String): Boolean {
        val digest = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
        val hash = digest.joinToString("") { "%02x".format(it) }
        return putSecret(KEY_GUARDIAN_PIN_HASH, hash)
    }

    fun verifyGuardianPin(pin: String): Boolean {
        val stored = getSecret(KEY_GUARDIAN_PIN_HASH)
        if (stored.isBlank()) return false
        val digest = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
        val hash = digest.joinToString("") { "%02x".format(it) }
        return stored == hash
    }

    fun clearAllSecrets() {
        prefs.edit().clear().commit()
    }

    companion object {
        private const val TAG = "SecureCredentialStore"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "arfin_ai_master_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        const val KEY_GUARDIAN_PIN_HASH = "guardian_pin_hash"
        const val KEY_GITHUB_TOKEN = "github_pat"
        const val KEY_VERCEL_TOKEN = "vercel_token"
        const val KEY_CUSTOM_BRIDGE_TOKEN = "pc_bridge_token"
        const val KEY_SMART_HOME_TOKEN = "smart_home_token"
        const val KEY_ELEVENLABS_API_KEY = "elevenlabs_api_key"
        const val KEY_CUSTOM_GEMINI_API_KEY = "custom_gemini_api_key"
    }
}
