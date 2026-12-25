package com.azimulkabir.actua.data.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NameMatchesTest {
    @Test
    fun aNameIsRankedByWhereTheTextIs() {
        assertEquals(NameMatch.EXACT, NameMatches.of("Café", "cafe"))
        assertEquals(NameMatch.STARTS_WITH, NameMatches.of("Cafe Rio", "cafe"))
        assertEquals(NameMatch.WORD_STARTS_WITH, NameMatches.of("Rio's Cafeteria", "cafe"))
        assertEquals(NameMatch.WORD_STARTS_WITH, NameMatches.of("Joint Savings", "sav jo"))
        assertEquals(NameMatch.CONTAINS, NameMatches.of("Decaf Encafe", "cafe"))
        assertNull(NameMatches.of("Cafe", "cafe rio"))
        assertNull(NameMatches.of("Cafe", " "))
    }

    @Test
    fun rankingPutsTheBestFirstAndKeepsTheOrderOfEqualNames() {
        val names = listOf("Supermarket", "Corner Market", "Market Hall", "Market", "Fish Market")
        assertEquals(
            listOf("Market", "Market Hall", "Corner Market", "Fish Market", "Supermarket"),
            NameMatches.ranked(names, "market") { it }.map { it.first },
        )
    }

    @Test
    fun aMatchThatNeedsTheDetailIsLoose() {
        val categories = listOf("Rent" to "Home", "Homeware" to "Shopping")
        val ranked = NameMatches.ranked(categories, "home", detail = { it.second }) { it.first }
        assertEquals(listOf("Homeware" to NameMatch.STARTS_WITH, "Rent" to NameMatch.CONTAINS), ranked.map { it.first.first to it.second })
        assertEquals(listOf("Rent"), NameMatches.ranked(categories, "home rent", detail = { it.second }) { it.first }.map { it.first.first })
    }

    @Test
    fun theBestOfSeveralListsLeavesOutLooseMatches() {
        val accounts = NameMatches.ranked(listOf("My Market", "Supermarket"), "market") { it }
        val payees = NameMatches.ranked(listOf("Market Hall", "Old Market"), "market") { it }
        assertEquals(listOf("Market Hall", "My Market", "Old Market"), NameMatches.best(listOf(accounts, payees), 4))
        assertEquals(listOf("Market Hall"), NameMatches.best(listOf(accounts, payees), 1))
    }
}
