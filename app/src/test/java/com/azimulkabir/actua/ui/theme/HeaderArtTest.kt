package com.azimulkabir.actua.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeaderArtTest {
    private val looks = AccentPalette.entries.map { AppLook(it) } +
        listOf(0xFFFFEB3B, 0xFF101010, 0xFFC2185B).map { AppLook(AccentPalette.Custom, it.toInt()) } +
        CatppuccinFlavor.dark.flatMap { flavor -> CatppuccinAccent.entries.map { AppLook(theme = CatppuccinTheme(flavor, it)) } } +
        PaletteTheme.entries.map { AppLook(theme = it) } +
        AccentPalette.entries.map { AppLook(theme = PureBlackTheme(it)) }

    /** The card's two states: money to budget, and more budgeted than there is. */
    private fun cards(look: AppLook, dark: Boolean) = look.colorScheme(dark).run {
        listOf(Triple(primaryContainer, onPrimaryContainer, primary), Triple(errorContainer, onErrorContainer, error))
    }

    @Test
    fun textStaysReadableOnEveryPartOfABackground() {
        for (look in looks) for (dark in listOf(false, true)) for ((container, text, accent) in cards(look, dark)) {
            val ink = headerArtInk(container, text, accent)
            // The patterns only use the ink and what lies between it and the plain card.
            for (step in 0..4) {
                val behind = lerp(container, ink, step / 4f)
                val name = "$look dark=$dark step=$step"
                assertReads(name, contrastRatio(text, behind), contrastRatio(text, container))
                fun caption(on: Color) = contrastRatio(text.copy(alpha = HERO_CAPTION_ALPHA).compositeOver(on), on)
                assertReads("$name caption", caption(behind), caption(container))
            }
        }
    }

    private fun assertReads(name: String, ratio: Double, plain: Double) {
        assertTrue("$name is $ratio:1, plain is $plain:1", ratio >= minOf(4.5, plain) - 0.02)
    }

    @Test
    fun aBackgroundCanBeSeenInEveryLook() {
        for (look in looks) for (dark in listOf(false, true)) {
            val (container, text, color) = cards(look, dark).first()
            val ratio = contrastRatio(headerArtInk(container, text, color), container)
            assertTrue("$look dark=$dark is $ratio:1", ratio >= 1.15)
        }
    }

    @Test
    fun onlyASupporterSeesTheChosenBackground() {
        assertEquals(HeaderArt.Waves, HeaderArt.shown(HeaderArt.Waves, perksAvailable = true, isSupporter = true))
        assertEquals(HeaderArt.Plain, HeaderArt.shown(HeaderArt.Waves, perksAvailable = true, isSupporter = false))
        assertEquals(HeaderArt.Plain, HeaderArt.shown(HeaderArt.Waves, perksAvailable = false, isSupporter = true))
    }

    @Test
    fun anUnknownBackgroundIsPlain() {
        assertEquals(HeaderArt.Plain, HeaderArt.fromKey(null))
        assertEquals(HeaderArt.Plain, HeaderArt.fromKey("photo"))
        HeaderArt.entries.forEach { assertEquals(it, HeaderArt.fromKey(it.key)) }
    }
}
