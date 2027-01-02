package com.azimulkabir.actua.model

import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.UUID

/** Ids for new `cleanup_groups` rows, as Actual 27.1.0's `resolveCleanupGroup` picks them. */
object CleanupGroupIds {
    private val NAMESPACE = UUID.fromString("6f1d6d0c-7c1b-4d52-9a35-2f0b8f4f3c11")

    /**
     * The id for a new group called [name]. It is derived from the name, so two devices that add the same
     * group offline create one row. A random id is used only when another group already has the derived one.
     */
    fun newId(name: String, existingIds: Set<String>): String =
        uuidV5(NAMESPACE, name.trim().lowercase()).takeIf { it !in existingIds } ?: UUID.randomUUID().toString()

    /** RFC 4122 name-based UUID, version 5 (SHA-1). */
    internal fun uuidV5(namespace: UUID, name: String): String {
        val digest = MessageDigest.getInstance("SHA-1")
        digest.update(ByteBuffer.allocate(16).putLong(namespace.mostSignificantBits).putLong(namespace.leastSignificantBits).array())
        val hash = ByteBuffer.wrap(digest.digest(name.toByteArray(Charsets.UTF_8)))
        val most = (hash.long and 0xF000L.inv()) or 0x5000L
        val least = (hash.long and 0x3FFFFFFFFFFFFFFFL) or Long.MIN_VALUE
        return UUID(most, least).toString()
    }
}
