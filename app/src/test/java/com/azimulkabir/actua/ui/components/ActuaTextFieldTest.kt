package com.azimulkabir.actua.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActuaTextFieldTest {
    @Test
    fun shakesWhenAnErrorArrivesWithoutTyping() {
        assertTrue(saveWasRefused(wasError = false, textBefore = "abc", isError = true, text = "abc"))
    }

    @Test
    fun staysStillWhenTypingCausesTheError() {
        assertFalse(saveWasRefused(wasError = false, textBefore = "ab", isError = true, text = "abc"))
    }

    @Test
    fun staysStillWhileTheErrorRemainsOrClears() {
        assertFalse(saveWasRefused(wasError = true, textBefore = "abc", isError = true, text = "abc"))
        assertFalse(saveWasRefused(wasError = true, textBefore = "abc", isError = false, text = "abc"))
    }
}
