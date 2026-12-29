package com.example.launcher

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Zero-dependency credential storage backed by Android Keystore (AES-256-GCM).
 * Never writes plaintext secrets to disk; falls back to process memory only if
 * the device/test environment does not expose AndroidKeyStore.
 */
class LocalCredentialVault(private val context: Context) {

    private val file: File
        get() = File(context.noBackupFilesDir, "velo_peer_hotspot.bin")

    @Volatile
    private var inMemoryFallback: String = ""

    fun saveHotspotPassphrase(passphrase: String) {
        if (passphrase.isEmpty()) {
            clearHotspotPassphrase()
            return
        }
        inMemoryFallback = passphrase
        runCatching {
            val secretKey = getOrCreateKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherText = cipher.doFinal(passphrase.toByteArray(StandardCharsets.UTF_8))
            val payload = Base64.encodeToString(iv, Base64.NO_WRAP) +
                ":" +
                Base64.encodeToString(cipherText, Base64.NO_WRAP)
            file.writeText(payload, StandardCharsets.UTF_8)
        }
    }

    fun loadHotspotPassphrase(): String {
        val loaded = runCatching {
            if (!file.exists()) return@runCatching ""
            val parts = file.readText(StandardCharsets.UTF_8).split(":", limit = 2)
            if (parts.size != 2) return@runCatching ""
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherText = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherText), StandardCharsets.UTF_8)
        }.getOrDefault("")
        return loaded.ifEmpty { inMemoryFallback }
    }

    fun clearHotspotPassphrase() {
        inMemoryFallback = ""
        runCatching {
            if (file.exists()) file.delete()
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "velo_peer_hotspot_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
