package com.azimulkabir.actua.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/** Budget status colors that belong to a theme, so the budget doesn't clash with it. */
class ThemeStatusColors(val success: Color, val warning: Color, val danger: Color)

/** The themes a supporter can choose. Names are stored, never ordinals. [displayName] is null where it is translated. */
enum class AppTheme(val displayName: String?) {
    /** Actua's own look, colored by the accent. Free for everyone. */
    Actua("Actua"),
    PureBlack(null),
    Catppuccin("Catppuccin"),
    Nord("Nord"),
    Gruvbox("Gruvbox"),
    Solarized("Solarized"),
    RosePine("Rosé Pine"),
    ;

    /** Whether the accent palettes still color this theme; the others bring their own colors. */
    val usesAccent: Boolean get() = this == Actua || this == PureBlack

    companion object {
        fun fromName(name: String?): AppTheme = entries.firstOrNull { it.name == name } ?: Actua
    }
}

/** A theme that covers the whole app: backgrounds, cards, text and, where it has them, status and chart colors. */
interface FullTheme {
    fun colorScheme(darkTheme: Boolean): ColorScheme

    /** The theme's own status colors, or null where Actua's usual ones apply. */
    fun statusColors(darkTheme: Boolean): ThemeStatusColors?

    /** The theme's blue for an overfunded goal, or null where Actua's usual one applies. */
    fun infoColor(darkTheme: Boolean): Color?

    /** Chart series, ordered so that neighbors differ in hue, or null where Actua's usual ones apply. */
    fun chartSeries(darkTheme: Boolean): List<Color>?
}

/**
 * Pure black for AMOLED screens. Dark mode is the chosen accent's scheme on a #000000 page; cards and dialogs keep
 * their tinted surfaces, which is what tells them apart. Light mode is the accent's own.
 */
data class PureBlackTheme(val accent: AccentPalette = AccentPalette.Violet, val customAccent: Int? = null) : FullTheme {
    override fun colorScheme(darkTheme: Boolean): ColorScheme {
        val scheme = accent.colorScheme(darkTheme, customAccent)
        if (!darkTheme) return scheme
        return scheme.copy(
            background = Color.Black, surface = Color.Black, surfaceDim = Color.Black, surfaceContainerLowest = Color.Black,
        )
    }

    override fun statusColors(darkTheme: Boolean): ThemeStatusColors? = null
    override fun infoColor(darkTheme: Boolean): Color? = null
    override fun chartSeries(darkTheme: Boolean): List<Color>? = null
}
