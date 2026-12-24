package com.azimulkabir.actua.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RollingAmountTextTest {
    private fun texts(amount: String) = amountPieces(amount).map { it.text }

    @Test fun digitsStandAloneAndEverythingElseStaysTogether() {
        assertEquals(listOf("−৳", "1", ",", "2", "3", "4", ".", "5", "0"), texts("−৳1,234.50"))
        assertEquals(listOf("1", "2", " kr"), texts("12 kr"))
        assertEquals(listOf("••••"), texts("••••"))
        assertTrue(amountPieces("").isEmpty())
    }

    @Test fun piecesJoinBackToTheAmount() {
        listOf("−৳1,234.50", "1 234,56 €", "د.إ 12", "0", "12.5%").forEach {
            assertEquals(it, texts(it).joinToString(""))
        }
    }

    @Test fun aPlaceKeepsItsNumberWhenTheAmountGrows() {
        val cents = amountPieces("$9.99").last()
        val grown = amountPieces("$10.00").last()
        assertEquals(cents.placeFromEnd, grown.placeFromEnd)
        assertEquals(listOf(4, 3, 2, 1, 0), amountPieces("$9.99").map { it.placeFromEnd })
    }
}
