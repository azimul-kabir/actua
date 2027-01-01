package com.azimulkabir.actua.data.preferences

import org.junit.Assert.assertEquals
import org.junit.Test

class DisplaySizeTest {
    @Test fun aMissingOrUnknownSavedValueIsTheDefault() {
        assertEquals(DisplaySize.Default, DisplaySize.fromStored(0))
        assertEquals(DisplaySize.Default, DisplaySize.fromStored(50))
    }

    @Test fun savedValuesRoundTrip() {
        DisplaySize.entries.forEach { assertEquals(it, DisplaySize.fromStored(it.percent)) }
    }

    @Test fun densityScalesWithTheChosenSize() {
        assertEquals(357, DisplaySize.Smaller.scaledDensity(420))
        assertEquals(378, DisplaySize.Small.scaledDensity(420))
        assertEquals(420, DisplaySize.Default.scaledDensity(420))
        assertEquals(462, DisplaySize.Large.scaledDensity(420))
    }

    @Test fun thePhonesDensityIsWorkedOutOnADisplayTheApplicationIsNotOn() {
        assertEquals(288, DisplaySize.Smaller.phoneDensity(drawnDensityDpi = 245, applicationDensityDpi = 288))
        assertEquals(160, DisplaySize.Smaller.phoneDensity(drawnDensityDpi = 136, applicationDensityDpi = 420))
        assertEquals(160, DisplaySize.Default.phoneDensity(drawnDensityDpi = 160, applicationDensityDpi = 420))
    }
}
