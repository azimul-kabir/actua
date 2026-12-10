package com.azimulkabir.actua.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.azimulkabir.actua.data.network.ClientCertificateInfo
import com.azimulkabir.actua.data.network.ClientIdentity
import com.azimulkabir.actua.data.network.loadClientIdentity
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The PKCS#12 client certificate the user imported for servers that require mutual TLS. The archive
 * and its password are encrypted with an Android Keystore AES key and kept out of settings backups.
 * Importing validates the file first, so a failed import stores nothing.
 */
class ClientCertificateStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    val isInstalled: Boolean get() = preferences.contains(PAYLOAD)

    /** Describes the stored certificate, or null when none is stored or it can no longer be read. */
    fun info(): ClientCertificateInfo? = identity()?.info

    /** Throws [com.azimulkabir.actua.data.network.ClientCertificateException] when the file is not usable. */
    fun import(pkcs12: ByteArray, password: CharArray): ClientCertificateInfo {
        val identity = loadClientIdentity(pkcs12, password)
        val payload = JSONObject()
            .put("p12", Base64.encodeToString(pkcs12, Base64.NO_WRAP))
            .put("password", String(password))
            .toString()
        val (encrypted, iv) = encrypt(payload)
        preferences.edit().putString(PAYLOAD, encrypted).putString(PAYLOAD_IV, iv).apply()
        cached = null
        return identity.info
    }

    fun remove() {
        preferences.edit().clear().apply()
        cached = null
    }

    /** Null when no certificate is stored, so requests behave exactly as before. */
    fun keyManagers() = identity()?.keyManagers()

    private fun identity(): ClientIdentity? {
        val encrypted = preferences.getString(PAYLOAD, null) ?: return null
        val iv = preferences.getString(PAYLOAD_IV, null) ?: return null
        cached?.takeIf { it.first == encrypted }?.let { return it.second }
        // Unreadable after a device transfer because the Keystore key stays behind.
        return runCatching {
            val json = JSONObject(decrypt(encrypted, iv))
            loadClientIdentity(Base64.decode(json.getString("p12"), Base64.NO_WRAP), json.getString("password").toCharArray())
        }.getOrNull()?.also { cached = encrypted to it }
    }

    private fun encrypt(plaintext: String): Pair<String, String> {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, secretKey()) }
        val encrypted = cipher.doFinal(plaintext.toByteArray())
        return Base64.encodeToString(encrypted, Base64.NO_WRAP) to Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
    }

    private fun decrypt(encrypted: String, iv: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
        }
        return cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP)).toString(Charsets.UTF_8)
    }

    private fun secretKey(): SecretKey = synchronized(keyLock) {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build(),
            )
            generateKey()
        }
    }

    companion object {
        private const val PREFERENCES = "client_certificate"
        private const val PAYLOAD = "payload"
        private const val PAYLOAD_IV = "payload_iv"
        private const val KEY_ALIAS = "actua_client_certificate"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private val keyLock = Any()

        @Volatile private var cached: Pair<String, ClientIdentity>? = null
    }
}
