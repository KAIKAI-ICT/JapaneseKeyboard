package com.kazumaproject.markdownhelperkeyboard.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy.SensitiveTemplateCipherCodec
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface TemplateContentCipher {
    fun encryptIfNeeded(plaintext: String): String
    fun decryptIfNeeded(stored: String): String
}

/**
 * Hardware-backed (when available) Android Keystore AES-256-GCM cipher for encrypting
 * sensitive user template values (e.g., passwords, PINs) at rest in Room.
 */
class AndroidKeystoreTemplateCipher : TemplateContentCipher {

    override fun encryptIfNeeded(plaintext: String): String {
        if (plaintext.isEmpty() || SensitiveTemplateCipherCodec.isEncrypted(plaintext)) {
            return plaintext
        }
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            SensitiveTemplateCipherCodec.encodeEnvelope(iv, ciphertext)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to encrypt sensitive template value", t)
            throw IllegalStateException("機密データの暗号化に失敗したため保存を中止しました", t)
        }
    }

    override fun decryptIfNeeded(stored: String): String {
        if (!SensitiveTemplateCipherCodec.isEncrypted(stored)) return stored
        val envelope = SensitiveTemplateCipherCodec.decodeEnvelope(stored) ?: return ""
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_BITS, envelope.iv)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), spec)
            String(cipher.doFinal(envelope.ciphertext), Charsets.UTF_8)
        }.onFailure {
            Log.w(TAG, "Failed to decrypt sensitive template value", it)
        }.getOrDefault("")
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val TAG = "TemplateCipher"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "sumire_template_aes_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
    }
}
