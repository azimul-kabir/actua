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

    @Test fun movingOnToAnotherScreenForgetsTheCard() {
        openFromCard("budget")
        opened.show("accounts")
        assertNull(opened.elementOf("budget"))
    }
}
