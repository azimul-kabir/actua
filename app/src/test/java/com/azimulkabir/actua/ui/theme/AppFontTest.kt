package com.azimulkabir.actua.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFontTest {
    private val bundled = AppFont.entries - AppFont.System

    @Test
    fun theSystemFontChangesNothing() {
        assertSame(AmountStyles.rowAmount, AppFont.System.styled(AmountStyles.rowAmount))
        assertEquals(Typography.bodyLarge, AppFont.System.typography(DesignStyle.Classic).bodyLarge)
        assertEquals(
            ExpressiveTypography.titleLargeEmphasized,
            AppFont.System.typography(DesignStyle.Expressive).titleLargeEmphasized,
        )
    }

    @Test
    fun everyStyleOfABundledFontHasFiguresOfOneWidth() {
        for (font in bundled) for (design in DesignStyle.entries) {
            val type = font.typography(design)
            for (style in listOf(type.displayLarge, type.titleMedium, type.bodyMedium, type.labelSmall, type.titleLargeEmphasized)) {
                assertEquals("$font", AppFont.TABULAR_FIGURES, style.fontFeatureSettings)
                assertEquals("$font", font.family, style.fontFamily)
            }
        }
    }

    @Test
    fun rowsKeepTheirHeightAndWeight() {
        for (font in bundled) {
            val style = font.styled(AmountStyles.rowAmount)
            assertEquals(AmountStyles.rowAmount.lineHeight, style.lineHeight)
            assertEquals(AmountStyles.rowAmount.fontWeight, style.fontWeight)
            assertTrue("$font is never larger", style.fontSize.value <= AmountStyles.rowAmount.fontSize.value)
        }
    }

    @Test
    fun anUnknownFontIsTheSystemFont() {
        assertEquals(AppFont.System, AppFont.fromKey(null))
        assertEquals(AppFont.System, AppFont.fromKey("comic"))
        AppFont.entries.forEach { assertEquals(it, AppFont.fromKey(it.key)) }
        assertEquals(AppFont.entries.size, AppFont.entries.map { it.key }.toSet().size)
    }

    @Test
    fun onlyASupporterSeesTheChosenFont() {
        val look = LookChoice(font = AppFont.Serif).appLook()
        assertEquals(AppFont.Serif, look.appliedFor(perksAvailable = true, isSupporter = true).font)
        assertEquals(AppFont.System, look.appliedFor(perksAvailable = true, isSupporter = false).font)
        assertNotEquals(AppFont.System, look.font)
    }
}
