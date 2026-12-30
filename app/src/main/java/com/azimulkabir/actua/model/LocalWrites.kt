package com.azimulkabir.actua.model

/**
 * How many changes were made on this device through one open budget. Figures that differ while this
 * did not move came from a sync.
 */
data class LocalWrites(val source: Int = 0, val count: Int = 0) {
    fun movedSince(before: LocalWrites): Boolean = source == before.source && count > before.count
}
