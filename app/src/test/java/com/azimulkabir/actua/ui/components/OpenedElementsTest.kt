package com.azimulkabir.actua.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenedElementsTest {
    private val opened = OpenedElements().apply { show("home") }

    private fun openFromCard(screen: String) {
        opened.open("card")
        opened.show(screen)
    }

    @Test fun aScreenBelongsToTheCardThatOpenedIt() {
        openFromCard("budget")
        assertEquals("card", opened.elementOf("budget"))
        assertNull(opened.elementOf("home"))
        assertTrue(opened.isOpened("card"))
    }

    @Test fun goingBackKeepsTheCardToShrinkInto() {
        openFromCard("budget")
        opened.show("home")
        assertEquals("card", opened.elementOf("budget"))
    }

    @Test fun openingTheScreenFromTheTabBarAfterwardsForgetsTheCard() {
        openFromCard("budget")
        opened.show("home")
        opened.show("budget")
        assertNull(opened.elementOf("budget"))
        assertFalse(opened.isOpened("card"))
    }

    private fun openAccount() {
        opened.show("accounts")
        opened.account = "checking"
        opened.show("register", fromRow = true)
    }

    @Test fun closingARegisterKeepsTheRowToShrinkInto() {
        openAccount()
        opened.show("accounts")
        assertTrue(opened.isOpened(accountElement("checking")))
    }

    @Test fun changingTabsAfterwardsForgetsTheRow() {
        openAccount()
        opened.show("accounts")
        opened.show("budget")
        assertFalse(opened.isOpened(accountElement("checking")))
        opened.show("accounts")
        assertFalse(opened.isOpened(accountElement("checking")))
    }

    @Test fun aTransactionOpenedFromARegisterKeepsBothRows() {
        openAccount()
        opened.transaction = "coffee"
        opened.show("transaction", fromRow = true)
        opened.show("register", fromRow = true)
        assertTrue(opened.isOpened(accountElement("checking")))
        assertTrue(opened.isOpened(transactionElement("coffee")))
    }

    @Test fun movingOnToAnotherScreenForgetsTheCard() {
        openFromCard("budget")
        opened.show("accounts")
        assertNull(opened.elementOf("budget"))
    }
}
