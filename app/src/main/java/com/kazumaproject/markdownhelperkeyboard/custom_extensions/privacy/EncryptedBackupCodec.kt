package com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class EncryptedBackupEnvelope(
    val format: String = EncryptedBackupCodec.FORMAT_ID,
    val kind: String,
    val kdf: String = EncryptedBackupCodec.KDF_ALGORITHM,
    val iterations: Int = EncryptedBackupCodec.DEFAULT_ITERATIONS,
    val salt: String,
    val iv: String,
    val payload: String
)

/**
 * Pure Kotlin / JDK-standard passphrase-based encrypted backup codec.
 * Uses PBKDF2WithHmacSHA256 + AES/GCM/NoPadding (256-bit key, random 16-byte salt,
 * random 12-byte IV, 128-bit GCM auth tag) so users can safely export and restore
 * sensitive templates (such as passwords/PINs) without writing plaintext to disk.
 */
object EncryptedBackupCodec {
    const val FORMAT_ID = "sumire-encrypted-backup-v1"
    const val KIND_TEMPLATES = "templates"
    const val KIND_FULL_BACKUP = "full_backup"
    const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    const val DEFAULT_ITERATIONS = 120_000
    const val MIN_ITERATIONS = 10_000
    const val MAX_ITERATIONS = 600_000
    const val MIN_PASSPHRASE_LENGTH = 8

    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val random = SecureRandom()

    fun isEncryptedEnvelope(raw: String): Boolean {
        val trimmed = raw.trimStart('\uFEFF').trim()
        return trimmed.startsWith("{") && trimmed.contains("\"$FORMAT_ID\"")
    }

    fun encrypt(
        plaintextJson: String,
        passphrase: String,
        kind: String,
        iterations: Int = DEFAULT_ITERATIONS
    ): String {
        require(passphrase.length >= MIN_PASSPHRASE_LENGTH) {
            "パスフレーズは${MIN_PASSPHRASE_LENGTH}文字以上で入力してください"
        }
        val safeIterations = iterations.coerceIn(MIN_ITERATIONS, MAX_ITERATIONS)
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val keyBytes = deriveKey(passphrase, salt, safeIterations)
        val ciphertext = try {
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, iv))
            cipher.doFinal(plaintextJson.toByteArray(Charsets.UTF_8))
        } finally {
            keyBytes.fill(0)
        }

        val envelope = EncryptedBackupEnvelope(
            format = FORMAT_ID,
            kind = kind,
            kdf = KDF_ALGORITHM,
            iterations = safeIterations,
            salt = SensitiveTemplateCipherCodec.encodeBase64(salt),
            iv = SensitiveTemplateCipherCodec.encodeBase64(iv),
            payload = SensitiveTemplateCipherCodec.encodeBase64(ciphertext)
        )
        return json.encodeToString(envelope)
    }

    fun decrypt(
        rawEnvelope: String,
        passphrase: String,
        expectedKind: String? = null
    ): String {
        require(passphrase.isNotEmpty()) { "パスフレーズを入力してください" }
        val cleaned = rawEnvelope.trimStart('\uFEFF')
        val envelope = json.decodeFromString<EncryptedBackupEnvelope>(cleaned)
        require(envelope.format == FORMAT_ID) { "未対応の暗号化形式です" }
        require(envelope.kdf == KDF_ALGORITHM) { "未対応の鍵導出方式です" }
        require(envelope.iterations in MIN_ITERATIONS..MAX_ITERATIONS) { "不正な反復回数です" }
        if (expectedKind != null) {
            require(envelope.kind == expectedKind) {
                "バックアップの種類が一致しません (${envelope.kind})"
            }
        }
        val salt = SensitiveTemplateCipherCodec.decodeBase64(envelope.salt)
            ?: throw IllegalArgumentException("salt の形式が不正です")
        val iv = SensitiveTemplateCipherCodec.decodeBase64(envelope.iv)
            ?: throw IllegalArgumentException("iv の形式が不正です")
        val ciphertext = SensitiveTemplateCipherCodec.decodeBase64(envelope.payload)
            ?: throw IllegalArgumentException("暗号化データの形式が不正です")
        require(salt.size == SALT_BYTES) { "salt 長が不正です" }
        require(iv.size == IV_BYTES) { "iv 長が不正です" }
        require(ciphertext.size >= SensitiveTemplateCipherCodec.MIN_CIPHERTEXT_BYTES) {
            "暗号化データが破損しています"
        }

        val keyBytes = deriveKey(passphrase, salt, envelope.iterations)
        val plaintextBytes = try {
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        } finally {
            keyBytes.fill(0)
        }
        return String(plaintextBytes, Charsets.UTF_8)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(KDF_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
