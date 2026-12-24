package com.azimulkabir.actua.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class DesignStyleTest {
    @Test fun missingOrUnknownChoiceKeepsTheClassicDesign() {
        assertEquals(DesignStyle.Classic, DesignStyle.fromStored(null))
        assertEquals(DesignStyle.Classic, DesignStyle.fromStored("future"))
    }

    @Test fun everyDesignRoundTrips() {
        DesignStyle.entries.forEach { assertEquals(it, DesignStyle.fromStored(it.stored)) }
    }
}
