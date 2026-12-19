package com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.AEADBadTagException

class EncryptedBackupCodecTest {

    @Test
    fun roundTripsPlaintextJsonWithPassphrase() {
        val secretJson = """[{"reading":"ぱす","content":"s3cr3t!P@ss","label":"パスワード"}]"""
        val encrypted = EncryptedBackupCodec.encrypt(
            plaintextJson = secretJson,
            passphrase = "correct horse battery",
            kind = EncryptedBackupCodec.KIND_TEMPLATES,
            iterations = 20_000
        )

        assertTrue(EncryptedBackupCodec.isEncryptedEnvelope(encrypted))
        assertFalse(encrypted.contains("s3cr3t!P@ss"))

        val decrypted = EncryptedBackupCodec.decrypt(
            rawEnvelope = encrypted,
            passphrase = "correct horse battery",
            expectedKind = EncryptedBackupCodec.KIND_TEMPLATES
        )
        assertEquals(secretJson, decrypted)
    }

    @Test(expected = AEADBadTagException::class)
    fun wrongPassphraseFailsAuthentication() {
        val encrypted = EncryptedBackupCodec.encrypt(
            plaintextJson = """{"version":1}""",
            passphrase = "my-strong-passphrase",
            kind = EncryptedBackupCodec.KIND_FULL_BACKUP,
            iterations = 20_000
        )
        EncryptedBackupCodec.decrypt(
            rawEnvelope = encrypted,
            passphrase = "wrong-passphrase-123",
            expectedKind = EncryptedBackupCodec.KIND_FULL_BACKUP
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsShortPassphrase() {
        EncryptedBackupCodec.encrypt(
            plaintextJson = "[]",
            passphrase = "short",
            kind = EncryptedBackupCodec.KIND_TEMPLATES,
            iterations = 20_000
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMismatchedBackupKind() {
        val encrypted = EncryptedBackupCodec.encrypt(
            plaintextJson = "[]",
            passphrase = "valid-passphrase-1",
            kind = EncryptedBackupCodec.KIND_TEMPLATES,
            iterations = 20_000
        )
        EncryptedBackupCodec.decrypt(
            rawEnvelope = encrypted,
            passphrase = "valid-passphrase-1",
            expectedKind = EncryptedBackupCodec.KIND_FULL_BACKUP
        )
    }

    @Test
    fun usesUniqueSaltAndIvPerEncryption() {
        val e1 = EncryptedBackupCodec.encrypt("[]", "same-passphrase-1", EncryptedBackupCodec.KIND_TEMPLATES, 20_000)
        val e2 = EncryptedBackupCodec.encrypt("[]", "same-passphrase-1", EncryptedBackupCodec.KIND_TEMPLATES, 20_000)
        assertNotEquals(e1, e2)
    }

    @Test
    fun detectsPlaintextAsNonEncrypted() {
        assertFalse(EncryptedBackupCodec.isEncryptedEnvelope("""[{"reading":"a","content":"b"}]"""))
    }
}
