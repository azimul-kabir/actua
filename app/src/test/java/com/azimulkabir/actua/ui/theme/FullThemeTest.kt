package com.azimulkabir.actua.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.azimulkabir.actua.ui.reports.charts.MAX_DONUT_SLICES
import com.azimulkabir.actua.ui.reports.charts.extendedSeries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FullThemeTest {
    private val pureBlack = AccentPalette.entries.map { PureBlackTheme(it, 0xFFFFEB3B.toInt()) }
    private val themes: List<FullTheme> = PaletteTheme.entries + pureBlack

    private fun forEachMode(themes: List<FullTheme> = this.themes, check: (String, FullTheme, Boolean) -> Unit) {
        for (theme in themes) for (dark in listOf(false, true)) check("$theme ${if (dark) "dark" else "light"}", theme, dark)
    }

    private fun cards(scheme: ColorScheme) = listOf(
        scheme.surfaceVariant, scheme.surfaceContainerLow, scheme.surfaceContainer,
        scheme.surfaceContainerHigh, scheme.surfaceContainerHighest,
    )

    @Test fun textReadsOnEveryColorItIsDrawnOn() = forEachMode { name, theme, dark ->
        val scheme = theme.colorScheme(dark)
        mapOf(
            "primary" to (scheme.onPrimary to scheme.primary),
            "primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
            "secondary" to (scheme.onSecondary to scheme.secondary),
            "secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
            "tertiary" to (scheme.onTertiary to scheme.tertiary),
            "tertiaryContainer" to (scheme.onTertiaryContainer to scheme.tertiaryContainer),
            "error" to (scheme.onError to scheme.error),
            "errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
            "background" to (scheme.onBackground to scheme.background),
            "surface" to (scheme.onSurface to scheme.surface),
            "inverse" to (scheme.inverseOnSurface to scheme.inverseSurface),
        ).forEach { (role, pair) ->
            val ratio = contrastRatio(pair.first, pair.second)
            assertTrue("$name $role is $ratio:1", ratio >= 4.5)
        }
        for (card in cards(scheme)) {
            assertTrue("$name onSurface on a card", contrastRatio(scheme.onSurface, card) >= 4.5)
            assertTrue("$name onSurfaceVariant on a card", contrastRatio(scheme.onSurfaceVariant, card) >= 4.5)
        }
    }

    @Test fun paletteStatusAndAccentColorsReadOnThePage() = forEachMode(PaletteTheme.entries) { name, theme, dark ->
        val scheme = theme.colorScheme(dark)
        val status = theme.statusColors(dark)!!
        mapOf(
            "primary" to scheme.primary, "secondary" to scheme.secondary, "tertiary" to scheme.tertiary,
            "success" to status.success, "warning" to status.warning, "danger" to status.danger, "info" to theme.infoColor(dark)!!,
        ).forEach { (role, color) ->
            assertTrue("$name $role on the page", contrastRatio(color, scheme.background) >= 4.5)
            assertTrue("$name $role on a card", contrastRatio(color, scheme.surfaceContainer) >= 3.0)
        }
        theme.chartSeries(dark)!!.forEach { assertTrue("$name chart series", contrastRatio(it, scheme.background) >= 3.0) }
    }

    @Test fun everyDonutSliceHasItsOwnReadableColor() = forEachMode(PaletteTheme.entries) { name, theme, dark ->
        val series = theme.chartSeries(dark)!!
        val extended = extendedSeries(series, dark)
        assertEquals("$name keeps its own colors first", series, extended.take(series.size))
        assertTrue("$name has ${extended.size} colors", extended.size >= MAX_DONUT_SLICES)
        assertEquals("$name repeats a color", extended.size, extended.distinct().size)
        val page = theme.colorScheme(dark).background
        extended.forEach { assertTrue("$name slice color on the page", contrastRatio(it, page) >= 3.0) }
    }

    @Test fun paletteStatusColorsAreToldApartByLightnessAsWellAsHue() = forEachMode(PaletteTheme.entries) { name, theme, dark ->
        val status = theme.statusColors(dark)!!
        assertTrue("$name success vs danger", contrastRatio(status.success, status.danger) >= 1.3)
        assertNotEquals("$name warning vs danger", status.warning, status.danger)
    }

    @Test fun paletteSurfacesStepInTheDirectionOfElevation() = forEachMode(PaletteTheme.entries) { name, theme, dark ->
        val scheme = theme.colorScheme(dark)
        val steps = listOf(
            scheme.surfaceContainerLowest, scheme.surfaceContainerLow, scheme.surfaceContainer,
            scheme.surfaceContainerHigh, scheme.surfaceContainerHighest,
        ).map { it.luminance() }
        assertTrue("$name $steps", steps.zipWithNext().all { (a, b) -> if (dark) a < b else a > b })
    }

    @Test fun pureBlackHasABlackPageAndCardsThatStandOut() {
        for (theme in pureBlack) {
            val scheme = theme.colorScheme(darkTheme = true)
            assertEquals(Color(0xFF000000), scheme.background)
            assertEquals(Color(0xFF000000), scheme.surface)
            for (card in cards(scheme)) assertTrue("${theme.accent} card", contrastRatio(card, scheme.background) >= 1.1)
        }
    }

    @Test fun pureBlackKeepsTheAccentAndItsLightMode() {
        for (theme in pureBlack) {
            val accent = theme.accent
            assertEquals(accent.colorScheme(true, theme.customAccent).primary, theme.colorScheme(true).primary)
            assertEquals(accent.colorScheme(false, theme.customAccent).background, theme.colorScheme(false).background)
            assertNull(theme.statusColors(true))
            assertNull(theme.chartSeries(true))
        }
    }

    @Test fun anUnknownStoredThemeIsActuasOwn() {
        assertEquals(AppTheme.Actua, AppTheme.fromName(null))
        assertEquals(AppTheme.Actua, AppTheme.fromName("Dracula"))
        assertEquals(AppTheme.RosePine, AppTheme.fromName("RosePine"))
    }
}
