package com.azimulkabir.actua.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer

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
    fun aLineIsAsTallAsInTheSystemFont() {
        val files = mapOf(AppFont.Rounded to "nunito", AppFont.Serif to "literata", AppFont.ClearDigits to "inter")
        assertEquals(bundled.toSet(), files.keys)
        for ((font, file) in files) {
            val (ascent, descent) = lineMetrics(File("src/main/res/font/$file.ttf"))
            assertEquals("$font above the baseline", ROBOTO_ASCENT, ascent * font.scale, 0.002f)
            assertEquals("$font below the baseline", ROBOTO_DESCENT, descent * font.scale, 0.002f)
        }
    }

    /** The ascent and descent in a font file's hhea table, as parts of the font size. */
    private fun lineMetrics(file: File): Pair<Float, Float> {
        val font = ByteBuffer.wrap(file.readBytes())
        val tables = (0 until font.getShort(4)).associate { i ->
            val entry = 12 + 16 * i
            String(ByteArray(4) { font.get(entry + it) }) to font.getInt(entry + 8)
        }
        val unitsPerEm = font.getShort(tables.getValue("head") + 18).toFloat()
        val hhea = tables.getValue("hhea")
        return font.getShort(hhea + 4) / unitsPerEm to -font.getShort(hhea + 6) / unitsPerEm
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

    private companion object {
        const val ROBOTO_ASCENT = 1900 / 2048f
        const val ROBOTO_DESCENT = 500 / 2048f
    }
}
