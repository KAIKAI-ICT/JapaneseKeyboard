package com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SensitiveTemplateCipherCodecTest {

    @Test
    fun roundTripsEnvelopeWithPureKotlinBase64() {
        val iv = ByteArray(SensitiveTemplateCipherCodec.GCM_IV_BYTES) { (it + 7).toByte() }
        val ciphertext = ByteArray(29) { (it * 3 + 11).toByte() }

        val encoded = SensitiveTemplateCipherCodec.encodeEnvelope(iv, ciphertext)
        assertTrue(SensitiveTemplateCipherCodec.isEncrypted(encoded))

        val decoded = SensitiveTemplateCipherCodec.decodeEnvelope(encoded)
        assertNotNull(decoded)
        assertArrayEquals(iv, decoded!!.iv)
        assertArrayEquals(ciphertext, decoded.ciphertext)
    }

    @Test
    fun rejectsPlaintextOrTruncatedEnvelope() {
        assertFalse(SensitiveTemplateCipherCodec.isEncrypted("S3cretPass"))
        assertNull(SensitiveTemplateCipherCodec.decodeEnvelope("S3cretPass"))
        assertNull(SensitiveTemplateCipherCodec.decodeEnvelope("${SensitiveTemplateCipherCodec.ENVELOPE_PREFIX}AAAA"))
        assertNull(SensitiveTemplateCipherCodec.decodeEnvelope("${SensitiveTemplateCipherCodec.ENVELOPE_PREFIX}!!!"))
    }

    @Test
    fun excludesSensitiveTemplatesFromDefaultExports() {
        assertTrue(SensitiveTemplateCipherCodec.shouldIncludeInPlaintextExport(isSensitive = false, includeSensitive = false))
        assertFalse(SensitiveTemplateCipherCodec.shouldIncludeInPlaintextExport(isSensitive = true, includeSensitive = false))
        assertTrue(SensitiveTemplateCipherCodec.shouldIncludeInPlaintextExport(isSensitive = true, includeSensitive = true))
    }
}
