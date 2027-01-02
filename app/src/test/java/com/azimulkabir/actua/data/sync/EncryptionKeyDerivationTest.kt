package com.azimulkabir.actua.data.sync

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.Base64

/**
 * Keys with the `kdf` settings Actual 27.1.0 stores. The keys and ciphertexts were made with the
 * `encryption-internals.electron.ts` of `@actual-app/core` 27.1.0 from a synthetic password.
 */
class EncryptionKeyDerivationTest {
    private val password = "correct horse battery staple"

    private fun info(kdf: String?) = ServerKeyInfo(
        id = "22222222-2222-2222-2222-222222222222",
        salt = "XfsOVKaxbU9A5bYyrQAasQrjy0Nvd3rllUW+ZRWCdTE=",
        test = """{"value":"0gCWQC/I6co+a/Cxo8wRmXk62N7BpgYKEbdAuiaVDyE=","meta":{""" +
            """"keyId":"22222222-2222-2222-2222-222222222222","algorithm":"aes-256-gcm",""" +
            """"iv":"2me8O0OZ35fk8XfP","authTag":"Yq+IU3LW/YVwBjno2jM1QQ=="}""" +
            kdf?.let { ""","kdf":$it""" }.orEmpty() + "}",
    )

    private val current = """{"algorithm":"pbkdf2-sha512","iterations":220000}"""

    @Test
    fun opensAKeyWithTheIterationsActualStored() {
        val loaded = EncryptionKeyManager.deriveAndValidate(password, info(current))
        assertEquals("hsjUdlYBKlAuT23vz9TEZnapz4i2gW8zMmijo/+ql+I=", Base64.getEncoder().encodeToString(loaded.key))
    }

    @Test
    fun rejectsAWrongPassword() {
        assertThrows(EncryptionKeyException.InvalidPassword::class.java) {
            EncryptionKeyManager.deriveAndValidate("incorrect password", info(current))
        }
    }

    @Test
    fun opensAnOlderKeyWithoutKdf() {
        val older = ServerKeyInfo(
            id = "22222222-2222-2222-2222-222222222222",
            salt = "XfsOVKaxbU9A5bYyrQAasQrjy0Nvd3rllUW+ZRWCdTE=",
            test = """{"value":"7MgjNMX/w2Z5UC7zzI+sg70EyZL+tXj5BePeCWy5guI=","meta":{""" +
                """"keyId":"22222222-2222-2222-2222-222222222222","algorithm":"aes-256-gcm",""" +
                """"iv":"QfQTs4WPL0lMuFuH","authTag":"+9kMdBFBjOUlCY7tYhq6gw=="}}""",
        )
        val loaded = EncryptionKeyManager.deriveAndValidate(password, older)
        assertEquals("C5SPIW2Fp7eRmnDhY8TmMUeJ6YgT4FCLWXbT4XJd/jE=", Base64.getEncoder().encodeToString(loaded.key))
    }

    @Test
    fun reportsAnUnsupportedKeyInsteadOfAWrongPassword() {
        assertThrows(EncryptionKeyException.UnsupportedKeyDerivation::class.java) {
            EncryptionKeyManager.deriveAndValidate(password, info("""{"algorithm":"argon2id","iterations":3}"""))
        }
    }

    @Test
    fun boundsTheStoredIterations() {
        fun iterations(raw: String) = KeyDerivation.iterations(JSONObject("""{"kdf":$raw}""").opt("kdf"))
        fun count(value: String) = iterations("""{"algorithm":"pbkdf2-sha512","iterations":$value}""")

        assertEquals(10_000, KeyDerivation.iterations(null))
        assertEquals(10_000, iterations("null"))
        assertEquals(10_000, count("10000"))
        assertEquals(10_000_000, count("10000000"))
        listOf("9999", "10000001", "220000.5", "\"220000\"", "null").forEach { assertNull(it, count(it)) }
        assertNull(iterations("\"pbkdf2-sha512\""))
        assertNull(iterations("""{"algorithm":"pbkdf2-sha512"}"""))
    }
}
