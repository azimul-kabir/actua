package com.azimulkabir.actua.data.sync

import org.json.JSONObject

/**
 * How an encryption key is derived from its password: Actual's `encryption/kdf.ts` (27.1.0). The
 * settings are the optional `kdf` entry of the key's test content on the server.
 */
object KeyDerivation {
    /** Keys created before Actual 27.1.0 have no `kdf` entry and always use this many. */
    const val LEGACY_ITERATIONS = 10_000
    private const val MAX_ITERATIONS = 10_000_000
    private const val ALGORITHM = "pbkdf2-sha512"

    /**
     * The PBKDF2 iterations [kdf] asks for, or null when this version can't derive such a key. The
     * value comes from the server, so it is bounded as in Actual: never weaker than the legacy
     * setting, and never high enough to hang the app.
     */
    fun iterations(kdf: Any?): Int? {
        if (kdf == null || kdf == JSONObject.NULL) return LEGACY_ITERATIONS
        if (kdf !is JSONObject || kdf.opt("algorithm") != ALGORITHM) return null
        val iterations = (kdf.opt("iterations") as? Number)?.toDouble() ?: return null
        if (iterations % 1.0 != 0.0 || iterations !in LEGACY_ITERATIONS.toDouble()..MAX_ITERATIONS.toDouble()) return null
        return iterations.toInt()
    }
}
