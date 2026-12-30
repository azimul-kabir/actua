package com.azimulkabir.actua.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IconColorTest {
    private val looks = AccentPalette.entries.map { AppLook(it) } +
        // A pale, a dark and a bright custom accent.
        listOf(0xFFFFEB3B, 0xFF101010, 0xFFC2185B).map { AppLook(AccentPalette.Custom, it.toInt()) } +
        CatppuccinFlavor.entries.flatMap { flavor -> CatppuccinAccent.entries.map { AppLook(theme = CatppuccinTheme(flavor, it)) } } +
        PaletteTheme.entries.map { AppLook(theme = it) } +
        AccentPalette.entries.map { AppLook(theme = PureBlackTheme(it)) }

    @Test
    fun everyColorIsClearOnEverySurfaceOfEveryTheme() {
        for (look in looks) for (dark in listOf(false, true)) {
            val scheme = look.colorScheme(dark)
            for (color in IconColor.entries) for ((index, surface) in IconColor.iconSurfaces(scheme).withIndex()) {
                val ratio = contrastRatio(color.on(scheme), surface)
                assertTrue("$color on surface $index of $look dark=$dark is $ratio:1", ratio >= IconColor.MIN_CONTRAST)
            }
        }
    }

    @Test
    fun theColorsStayApartFromEachOther() {
        for (look in looks) for (dark in listOf(false, true)) {
            val scheme = look.colorScheme(dark)
            assertEquals("$look dark=$dark", IconColor.entries.size, IconColor.entries.map { it.on(scheme) }.toSet().size)
        }
    }

    @Test
    fun anUnknownKeyIsTheTextColor() {
        assertNull(IconColor.fromKey(null))
        assertNull(IconColor.fromKey("mauve"))
        IconColor.entries.forEach { assertEquals(it, IconColor.fromKey(it.key)) }
    }
}
