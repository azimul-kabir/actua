package com.azimulkabir.actua.ui.transactions

import org.junit.Assert.assertEquals
import org.junit.Test

class StartingAccountTest {
    private val options = listOf("Checking", "Savings")

    @Test fun withoutADefaultNothingIsSelected() {
        assertEquals("", startingAccount(null, options, null))
    }

    @Test fun theDefaultIsSelected() {
        assertEquals("Savings", startingAccount("Savings", options, null))
    }

    @Test fun aDefaultThatCanNoLongerBePickedIsNotReplaced() {
        assertEquals("", startingAccount("Closed", options, null))
    }

    @Test fun aTransferDoesNotStartInTheAccountItEndsIn() {
        assertEquals("", startingAccount("Savings", options, "Savings"))
        assertEquals("Checking", startingAccount("Checking", options, "Savings"))
    }
}
