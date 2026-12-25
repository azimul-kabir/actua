package com.azimulkabir.actua.data.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTextTest {
    @Test
    fun foldsCaseInEveryAlphabetAndAccentsOnLatinAndGreek() {
        assertEquals("cafe lodz ore", SearchText.fold("CAFÉ Łódź Øre"))
        assertEquals("елка и йод", SearchText.fold("Ёлка И ЙОД"))
        assertEquals("καφεσ", SearchText.fold("Καφές"))
        assertEquals("ガソリン", SearchText.fold("ガソリン"))
        assertEquals("cafe", SearchText.foldWord("cafe\u0301"))
    }

    @Test
    fun foldingKeepsEveryIndex() {
        for (text in listOf("İstanbul ß", "한국 😀 Ünal", "e\u0301clair")) assertEquals(text.length, SearchText.fold(text).length)
    }

    @Test
    fun aPatternListsEveryFormOfALetterAndEscapesWildcards() {
        val e = SearchText.containsPattern("é")
        assertTrue(e.startsWith("*[e") && e.endsWith("]*"))
        for (form in "eEéÉèêë") assertTrue(form in e)
        assertFalse('f' in e)
        assertEquals("*1[*][?][[]]%_ガ*", SearchText.containsPattern("1*?[]%_ガ"))
    }

    @Test
    fun namesAndHighlightsFollowTheSameRules() {
        assertEquals(NameMatch.EXACT, NameMatches.of("Café Муравей", "cafe МУРАВЕЙ"))
        assertEquals(listOf(4..7), SearchWords.ranges("The Café", listOf("cafe")))
    }
}
