package com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy

/**
 * Pure Kotlin envelope codec for encrypted sensitive templates and export filtering.
 * Uses a self-contained RFC 4648 Base64 encoder/decoder so it runs identically on
 * Android API 24+ and JVM unit tests without requiring java.util.Base64 (API 26+).
 */
data class EncryptedEnvelope(
    val iv: ByteArray,
    val ciphertext: ByteArray
)

object SensitiveTemplateCipherCodec {
    const val ENVELOPE_PREFIX = "ENC_V1:"
    const val GCM_IV_BYTES = 12
    const val MIN_CIPHERTEXT_BYTES = 16 // GCM auth tag length

    private const val BASE64_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    private val BASE64_DECODE_TABLE = IntArray(128) { -1 }.apply {
        BASE64_ALPHABET.forEachIndexed { idx, ch ->
            this[ch.code] = idx
        }
    }

    fun isEncrypted(storedValue: String): Boolean {
        return storedValue.startsWith(ENVELOPE_PREFIX)
    }

    fun encodeEnvelope(iv: ByteArray, ciphertext: ByteArray): String {
        require(iv.size == GCM_IV_BYTES) { "GCM IV must be $GCM_IV_BYTES bytes" }
        require(ciphertext.size >= MIN_CIPHERTEXT_BYTES) { "Ciphertext too short" }
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return ENVELOPE_PREFIX + encodeBase64(combined)
    }

    fun decodeEnvelope(storedValue: String): EncryptedEnvelope? {
        if (!isEncrypted(storedValue)) return null
        val encoded = storedValue.removePrefix(ENVELOPE_PREFIX)
        val combined = decodeBase64(encoded) ?: return null
        if (combined.size < GCM_IV_BYTES + MIN_CIPHERTEXT_BYTES) return null
        val iv = combined.copyOfRange(0, GCM_IV_BYTES)
        val ciphertext = combined.copyOfRange(GCM_IV_BYTES, combined.size)
        return EncryptedEnvelope(iv = iv, ciphertext = ciphertext)
    }

    fun shouldIncludeInPlaintextExport(
        isSensitive: Boolean,
        includeSensitive: Boolean
    ): Boolean = !isSensitive || includeSensitive

    internal fun encodeBase64(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val out = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val hasB2 = i + 2 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0

            val triple = (b0 shl 16) or (b1 shl 8) or b2
            out.append(BASE64_ALPHABET[(triple ushr 18) and 0x3F])
            out.append(BASE64_ALPHABET[(triple ushr 12) and 0x3F])
            out.append(if (hasB1) BASE64_ALPHABET[(triple ushr 6) and 0x3F] else '=')
            out.append(if (hasB2) BASE64_ALPHABET[triple and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    internal fun decodeBase64(input: String): ByteArray? {
        val clean = input.trim()
        if (clean.isEmpty()) return ByteArray(0)
        if (clean.length % 4 != 0) return null
        val pad = when {
            clean.endsWith("==") -> 2
            clean.endsWith("=") -> 1
            else -> 0
        }
        val outLen = (clean.length / 4) * 3 - pad
        val out = ByteArray(outLen)
        var inIdx = 0
        var outIdx = 0
        while (inIdx < clean.length) {
            val c0 = decodeChar(clean[inIdx])
            val c1 = decodeChar(clean[inIdx + 1])
            val ch2 = clean[inIdx + 2]
            val ch3 = clean[inIdx + 3]
            val c2 = if (ch2 == '=') 0 else decodeChar(ch2)
            val c3 = if (ch3 == '=') 0 else decodeChar(ch3)
            if (c0 < 0 || c1 < 0 || (ch2 != '=' && c2 < 0) || (ch3 != '=' && c3 < 0)) {
                return null
            }
            val triple = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            if (outIdx < outLen) out[outIdx++] = ((triple ushr 16) and 0xFF).toByte()
            if (outIdx < outLen) out[outIdx++] = ((triple ushr 8) and 0xFF).toByte()
            if (outIdx < outLen) out[outIdx++] = (triple and 0xFF).toByte()
            inIdx += 4
        }
        return out
    }

    private fun decodeChar(ch: Char): Int {
        val code = ch.code
        return if (code in 0..127) BASE64_DECODE_TABLE[code] else -1
    }
}
