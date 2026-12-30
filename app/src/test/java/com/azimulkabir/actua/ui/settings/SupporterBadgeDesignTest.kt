package com.azimulkabir.actua.ui.settings

import com.azimulkabir.actua.ui.theme.AccentPalette
import com.azimulkabir.actua.ui.theme.AppLook
import com.azimulkabir.actua.ui.theme.CatppuccinAccent
import com.azimulkabir.actua.ui.theme.CatppuccinFlavor
import com.azimulkabir.actua.ui.theme.CatppuccinTheme
import com.azimulkabir.actua.ui.theme.PaletteTheme
import com.azimulkabir.actua.ui.theme.PureBlackTheme
import com.azimulkabir.actua.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SupporterBadgeDesignTest {
    @Test
    fun everyBadgeIsClearInEveryTheme() {
        val looks = AccentPalette.entries.map { AppLook(it) } +
            CatppuccinFlavor.entries.flatMap { flavor -> CatppuccinAccent.entries.map { AppLook(theme = CatppuccinTheme(flavor, it)) } } +
            PaletteTheme.entries.map { AppLook(theme = it) } +
            AccentPalette.entries.map { AppLook(theme = PureBlackTheme(it)) }
        for (look in looks) for (dark in listOf(false, true)) for (design in SupporterBadgeDesign.entries) {
            val (shape, icon) = design.colors(look.colorScheme(dark))
            val ratio = contrastRatio(shape, icon)
            assertTrue("$design in $look dark=$dark is $ratio:1", ratio >= 3.0)
        }
    }

    @Test
    fun anUnknownDesignIsTheHeart() {
        assertEquals(SupporterBadgeDesign.Heart, SupporterBadgeDesign.fromKey(null))
        assertEquals(SupporterBadgeDesign.Heart, SupporterBadgeDesign.fromKey("gold"))
        SupporterBadgeDesign.entries.forEach { assertEquals(it, SupporterBadgeDesign.fromKey(it.key)) }
    }
}
