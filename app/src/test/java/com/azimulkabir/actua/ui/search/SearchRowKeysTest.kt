package com.azimulkabir.actua.ui.search

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchRowKeysTest {
    @Test fun rowsWithTheSameNameGetDifferentKeys() {
        val keys = rowKeys("Categories", listOf("Food", "Rent", "Food"))
        assertEquals(3, keys.toSet().size)
    }

    @Test fun aRowKeepsItsKeyWhenOthersLeave() {
        assertEquals(rowKeys("Payees", listOf("Shop")).single(), rowKeys("Payees", listOf("Bakery", "Shop"))[1])
    }
}
