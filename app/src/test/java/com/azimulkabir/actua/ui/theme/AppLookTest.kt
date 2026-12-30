package com.azimulkabir.actua.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLookTest {
    private val stored = AppLook(AccentPalette.Custom, 0xFF123456.toInt(), CatppuccinTheme(CatppuccinFlavor.Frappe))

    @Test
    fun aLapseShowsTheDefaultLookAndSupportReturningShowsTheStoredOneAgain() {
        repeat(2) {
            assertEquals(stored, stored.appliedFor(perksAvailable = true, isSupporter = true))
            assertEquals(AppLook(), stored.appliedFor(perksAvailable = true, isSupporter = false))
        }
    }

    @Test
    fun aFreeAccentChosenWhileLapsedIsWhatShowsWhenSupportReturns() {
        val changed = stored.copy(accent = AccentPalette.Violet, catppuccin = null)
        assertEquals(AccentPalette.Violet, changed.appliedFor(perksAvailable = true, isSupporter = true).accent)
    }

    @Test
    fun aBuildWithoutSupporterExtrasAlwaysShowsTheDefaultLook() {
        assertEquals(AppLook(), stored.appliedFor(perksAvailable = false, isSupporter = true))
    }
}
