package com.azimulkabir.actua.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class HighlightedTextTest {
    @Test fun findsEveryMatchWhateverItsCase() {
        assertEquals(listOf(0..1, 2..3, 5..6), matchRanges("Cocoacola", "co"))
        assertEquals(listOf(0..1), matchRanges("aaa", "aa"))
        assertEquals(listOf(0..5, 7..10, 16..19), matchRanges("Coffee Shop and Shop", "shop coffee"))
    }

    @Test fun findsNothingForAnEmptyOrAbsentTerm() {
        assertEquals(emptyList<IntRange>(), matchRanges("Groceries", ""))
        assertEquals(emptyList<IntRange>(), matchRanges("Groceries", "rent"))
    }
}
