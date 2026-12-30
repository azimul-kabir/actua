package com.azimulkabir.actua.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// The color values are the palettes' own, except the surface steps marked "between", which the palettes don't have.
// Sources and licenses are in NOTICE.md. Do not tune the hex values for contrast: PaletteTheme does that.

/** One mode of a palette theme. */
internal class ThemePalette(
    val base: Color, val text: Color, val subtext: Color,
    /** Below the page, then the card surfaces in order of elevation. */
    val lowest: Color, val low: Color, val mid: Color, val high: Color, val highest: Color,
    val outline: Color,
    val primary: Color, val secondary: Color, val tertiary: Color,
    val red: Color, val amber: Color, val green: Color, val blue: Color,
    val series: List<Color>,
)

/**
 * A theme drawn from a published palette with a light and a dark mode. Some palettes are softer than WCAG AA, so a
 * color that would be hard to read is moved towards black or white, only as far as it takes; the page, card and text
 * colors stay the palette's own wherever they already read.
 */
enum class PaletteTheme(internal val light: ThemePalette, internal val dark: ThemePalette) : FullTheme {
    Nord(NordLight, NordDark),
    Gruvbox(GruvboxLight, GruvboxDark),
    Solarized(SolarizedLight, SolarizedDark),
    RosePine(RosePineDawn, RosePineMain),
    ;

    private val lightColors by lazy { ReadablePalette(light, dark = false) }
    private val darkColors by lazy { ReadablePalette(dark, dark = true) }
    private val lightScheme by lazy { lightColors.scheme(inversePrimary = darkColors.primary) }
    private val darkScheme by lazy { darkColors.scheme(inversePrimary = lightColors.primary) }

    private fun colors(darkTheme: Boolean) = if (darkTheme) darkColors else lightColors

    override fun colorScheme(darkTheme: Boolean): ColorScheme = if (darkTheme) darkScheme else lightScheme
    override fun statusColors(darkTheme: Boolean): ThemeStatusColors = colors(darkTheme).status
    override fun infoColor(darkTheme: Boolean): Color = colors(darkTheme).blue
    override fun chartSeries(darkTheme: Boolean): List<Color> = colors(darkTheme).series
}

/** [palette] with every color that carries meaning readable on the page and on cards. */
private class ReadablePalette(private val palette: ThemePalette, private val dark: Boolean) {
    private val away = if (dark) Color.White else Color.Black
    private val high = ease(palette.high, palette.mid) { contrastRatio(palette.text, it) >= TEXT }
    private val highest = ease(palette.highest, high) { contrastRatio(palette.text, it) >= TEXT }

    private fun readable(color: Color, min: Double = TEXT, alsoIf: (Color) -> Boolean = { true }): Color =
        ease(color, away) { contrastRatio(it, palette.base) >= min && contrastRatio(it, palette.mid) >= minOf(min, CARD) && alsoIf(it) }

    val primary = readable(palette.primary)
    private val secondary = readable(palette.secondary)
    private val tertiary = readable(palette.tertiary)
    val blue = readable(palette.blue)
    val series = palette.series.map { readable(it, min = GRAPHIC) }

    /** On track and overspent also differ in lightness, for red-green color blindness. */
    val status: ThemeStatusColors = if (dark) {
        val danger = readable(palette.red)
        ThemeStatusColors(readable(palette.green) { contrastRatio(it, danger) >= STATUS_APART }, readable(palette.amber), danger)
    } else {
        val success = readable(palette.green)
        ThemeStatusColors(success, readable(palette.amber), readable(palette.red) { contrastRatio(it, success) >= STATUS_APART })
    }

    private fun container(color: Color): Color =
        ease(lerp(palette.base, color, if (dark) 0.30f else 0.22f), palette.base) { contrastRatio(palette.text, it) >= CONTAINER_TEXT }

    private fun on(color: Color): Color =
        CatppuccinScheme.readableOn(color, listOf(palette.base, palette.text))

    fun scheme(inversePrimary: Color): ColorScheme {
        val subtext = ease(palette.subtext, palette.text) { text ->
            listOf(palette.base, palette.low, palette.mid, high, highest).all { contrastRatio(text, it) >= TEXT }
        }
        val error = status.danger
        return (if (dark) darkColorScheme() else lightColorScheme()).copy(
            primary = primary, onPrimary = on(primary),
            primaryContainer = container(primary), onPrimaryContainer = palette.text,
            inversePrimary = inversePrimary,
            secondary = secondary, onSecondary = on(secondary),
            secondaryContainer = container(secondary), onSecondaryContainer = palette.text,
            tertiary = tertiary, onTertiary = on(tertiary),
            tertiaryContainer = container(tertiary), onTertiaryContainer = palette.text,
            error = error, onError = on(error),
            errorContainer = container(error), onErrorContainer = palette.text,
            background = palette.base, onBackground = palette.text,
            surface = palette.base, onSurface = palette.text,
            surfaceVariant = palette.mid, onSurfaceVariant = subtext,
            outline = palette.outline, outlineVariant = highest,
            scrim = Color.Black,
            inverseSurface = palette.text, inverseOnSurface = palette.base,
            surfaceDim = if (dark) palette.base else palette.mid,
            surfaceBright = if (dark) high else palette.base,
            surfaceContainerLowest = palette.lowest, surfaceContainerLow = palette.low, surfaceContainer = palette.mid,
            surfaceContainerHigh = high, surfaceContainerHighest = highest,
        )
    }

    private companion object {
        const val TEXT = 4.5
        const val CARD = 3.5
        const val GRAPHIC = 3.0
        const val STATUS_APART = 1.35

        /** As in [CatppuccinScheme]: surfaces drawn over a container, such as a widget's tiles, must still read at 4.5:1. */
        const val CONTAINER_TEXT = 5.5

        /** [color] moved towards [towards] in small steps until it is [ok]. */
        fun ease(color: Color, towards: Color, ok: (Color) -> Boolean): Color {
            for (step in 0..40) lerp(color, towards, step / 40f).let { if (ok(it)) return it }
            return towards
        }
    }
}

private val NordDark = ThemePalette(
    base = Color(0xFF2E3440), text = Color(0xFFECEFF4), subtext = Color(0xFFD8DEE9),
    lowest = Color(0xFF272C36), low = Color(0xFF353B49), // between
    mid = Color(0xFF3B4252), high = Color(0xFF434C5E), highest = Color(0xFF4C566A),
    outline = Color(0xFF81A1C1),
    primary = Color(0xFF88C0D0), secondary = Color(0xFF81A1C1), tertiary = Color(0xFFB48EAD),
    red = Color(0xFFBF616A), amber = Color(0xFFEBCB8B), green = Color(0xFFA3BE8C), blue = Color(0xFF81A1C1),
    series = listOf(
        Color(0xFF88C0D0), Color(0xFFD08770), Color(0xFFA3BE8C), Color(0xFFB48EAD),
        Color(0xFFEBCB8B), Color(0xFF5E81AC), Color(0xFFBF616A), Color(0xFF8FBCBB),
    ),
)

private val NordLight = ThemePalette(
    base = Color(0xFFECEFF4), text = Color(0xFF2E3440), subtext = Color(0xFF4C566A),
    lowest = Color(0xFFECEFF4), low = Color(0xFFE5E9F0), mid = Color(0xFFDFE4ED), // between
    high = Color(0xFFD8DEE9), highest = Color(0xFFCDD4E1), // between
    outline = Color(0xFF4C566A),
    primary = Color(0xFF5E81AC), secondary = Color(0xFF81A1C1), tertiary = Color(0xFFB48EAD),
    red = Color(0xFFBF616A), amber = Color(0xFFD08770), green = Color(0xFFA3BE8C), blue = Color(0xFF5E81AC),
    series = NordDark.series,
)

private val GruvboxDark = ThemePalette(
    base = Color(0xFF282828), text = Color(0xFFEBDBB2), subtext = Color(0xFFD5C4A1),
    lowest = Color(0xFF1D2021), low = Color(0xFF32302F), mid = Color(0xFF3C3836),
    high = Color(0xFF504945), highest = Color(0xFF665C54),
    outline = Color(0xFFA89984),
    primary = Color(0xFF83A598), secondary = Color(0xFFD3869B), tertiary = Color(0xFFFABD2F),
    red = Color(0xFFFB4934), amber = Color(0xFFFE8019), green = Color(0xFFB8BB26), blue = Color(0xFF83A598),
    series = listOf(
        Color(0xFF83A598), Color(0xFFFE8019), Color(0xFFB8BB26), Color(0xFFD3869B),
        Color(0xFFFABD2F), Color(0xFF8EC07C), Color(0xFFFB4934), Color(0xFFA89984),
    ),
)

private val GruvboxLight = ThemePalette(
    base = Color(0xFFFBF1C7), text = Color(0xFF282828), subtext = Color(0xFF504945),
    lowest = Color(0xFFFBF1C7), low = Color(0xFFF2E5BC), mid = Color(0xFFEBDBB2),
    high = Color(0xFFE0CFA9), // between
    highest = Color(0xFFD5C4A1),
    outline = Color(0xFF7C6F64),
    primary = Color(0xFF076678), secondary = Color(0xFF8F3F71), tertiary = Color(0xFFB57614),
    red = Color(0xFF9D0006), amber = Color(0xFFAF3A03), green = Color(0xFF79740E), blue = Color(0xFF076678),
    series = listOf(
        Color(0xFF076678), Color(0xFFAF3A03), Color(0xFF79740E), Color(0xFF8F3F71),
        Color(0xFFB57614), Color(0xFF427B58), Color(0xFF9D0006), Color(0xFF7C6F64),
    ),
)

private val SolarizedSeries = listOf(
    Color(0xFF268BD2), Color(0xFFCB4B16), Color(0xFF859900), Color(0xFFD33682),
    Color(0xFFB58900), Color(0xFF6C71C4), Color(0xFF2AA198), Color(0xFFDC322F),
)

private val SolarizedDark = ThemePalette(
    base = Color(0xFF002B36), text = Color(0xFFEEE8D5), subtext = Color(0xFF93A1A1),
    lowest = Color(0xFF00212B), low = Color(0xFF04313C), // between
    mid = Color(0xFF073642), high = Color(0xFF0F414E), highest = Color(0xFF184C5A), // between
    outline = Color(0xFF839496),
    primary = Color(0xFF268BD2), secondary = Color(0xFF2AA198), tertiary = Color(0xFF6C71C4),
    red = Color(0xFFDC322F), amber = Color(0xFFB58900), green = Color(0xFF859900), blue = Color(0xFF268BD2),
    series = SolarizedSeries,
)

private val SolarizedLight = ThemePalette(
    base = Color(0xFFFDF6E3), text = Color(0xFF073642), subtext = Color(0xFF586E75),
    lowest = Color(0xFFFDF6E3), low = Color(0xFFF5EFDC), // between
    mid = Color(0xFFEEE8D5), high = Color(0xFFE6E0CC), highest = Color(0xFFDDD6C1), // between
    outline = Color(0xFF657B83),
    primary = Color(0xFF268BD2), secondary = Color(0xFF2AA198), tertiary = Color(0xFF6C71C4),
    red = Color(0xFFDC322F), amber = Color(0xFFB58900), green = Color(0xFF859900), blue = Color(0xFF268BD2),
    series = SolarizedSeries,
)

private val RosePineMain = ThemePalette(
    base = Color(0xFF191724), text = Color(0xFFE0DEF4), subtext = Color(0xFF908CAA),
    lowest = Color(0xFF12101B), // between
    low = Color(0xFF1F1D2E), mid = Color(0xFF26233A), high = Color(0xFF403D52), highest = Color(0xFF524F67),
    outline = Color(0xFF908CAA),
    primary = Color(0xFFC4A7E7), secondary = Color(0xFFEBBCBA), tertiary = Color(0xFF31748F),
    // Rosé Pine has no green; it uses foam (dark) and pine (light) for success.
    red = Color(0xFFEB6F92), amber = Color(0xFFF6C177), green = Color(0xFF9CCFD8), blue = Color(0xFFC4A7E7),
    series = listOf(
        Color(0xFFC4A7E7), Color(0xFFF6C177), Color(0xFF9CCFD8), Color(0xFFEB6F92), Color(0xFF31748F), Color(0xFFEBBCBA),
    ),
)

private val RosePineDawn = ThemePalette(
    base = Color(0xFFFAF4ED), text = Color(0xFF575279), subtext = Color(0xFF797593),
    lowest = Color(0xFFFAF4ED), low = Color(0xFFF6EEE7), // between
    mid = Color(0xFFF2E9E1), high = Color(0xFFDFDAD9), highest = Color(0xFFCECACD),
    outline = Color(0xFF797593),
    primary = Color(0xFF907AA9), secondary = Color(0xFFD7827E), tertiary = Color(0xFF56949F),
    red = Color(0xFFB4637A), amber = Color(0xFFEA9D34), green = Color(0xFF286983), blue = Color(0xFF907AA9),
    series = listOf(
        Color(0xFF907AA9), Color(0xFFEA9D34), Color(0xFF56949F), Color(0xFFB4637A), Color(0xFF286983), Color(0xFFD7827E),
    ),
)
