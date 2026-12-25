package com.azimulkabir.actua.data.search

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentGlobalSearchesTest {
    @Test
    fun theNewestComesFirstAndOnlyEightAreKept() {
        val searches = (1..10).fold(emptyList<String>()) { list, number -> RecentGlobalSearches.added(list, "shop $number") }
        assertEquals((10 downTo 3).map { "shop $it" }, searches)
    }

    @Test
    fun theSameSearchTypedAnotherWayIsKeptOnce() {
        assertEquals(listOf("Café", "rent"), RecentGlobalSearches.added(listOf("rent", "cafe"), " Café "))
    }

    @Test
    fun blankAndVeryLongSearchesAreNotKept() {
        assertEquals(listOf("rent"), RecentGlobalSearches.added(listOf("rent"), "  "))
        assertEquals(listOf("rent"), RecentGlobalSearches.added(listOf("rent"), "a".repeat(101)))
    }

    @Test
    fun anUnreadableValueCountsAsNoSearches() {
        assertEquals(emptyList<String>(), RecentGlobalSearches.decode("{broken"))
        assertEquals(emptyList<String>(), RecentGlobalSearches.decode(null))
        assertEquals(listOf("rent"), RecentGlobalSearches.decode("""["rent", ""]"""))
    }
}
