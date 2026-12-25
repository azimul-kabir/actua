package com.azimulkabir.actua.data.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchWordsTest {
    @Test
    fun splitsOnAnySpaceAndDropsRepeats() {
        assertEquals(listOf("coffee", "march"), SearchWords.of("  coffee \t march coffee "))
        assertEquals(emptyList<String>(), SearchWords.of("   "))
    }

    @Test
    fun aVeryLongSearchKeepsItsLastWordsTogether() {
        val words = SearchWords.of((1..20).joinToString(" "))
        assertEquals(12, words.size)
        assertEquals("12 13 14 15 16 17 18 19 20", words.last())
    }

    @Test
    fun aNameMatchesWhenItHasEveryWordInAnyOrder() {
        assertTrue(SearchWords.matches("Corner Coffee Shop", listOf("shop", "corner")))
        assertFalse(SearchWords.matches("Corner Coffee Shop", listOf("shop", "march")))
        assertFalse(SearchWords.matches("Corner Coffee Shop", emptyList()))
    }

    @Test
    fun overlappingMatchesAreJoined() {
        assertEquals(listOf(0..5, 7..10), SearchWords.ranges("Coffee shop", listOf("coff", "ffee", "shop")))
    }
}
