package com.azimulkabir.actua.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * The colors a supporter can give a Lucide icon. [key] is stored on the device. The hue is a starting point: [on]
 * moves it towards black or white until it is clear on every surface of the theme in use.
 */
enum class IconColor(val key: String, private val light: Color, private val dark: Color) {
    Red("red", Color(0xFFC62828), Color(0xFFFF8A80)),
    Orange("orange", Color(0xFFC2560C), Color(0xFFFFAB73)),
    Yellow("yellow", Color(0xFF8F6B00), Color(0xFFF2CC5B)),
    Green("green", Color(0xFF2E7D32), Color(0xFF8BD48F)),
    Teal("teal", Color(0xFF00796B), Color(0xFF6FD3C5)),
    Blue("blue", Color(0xFF1565C0), Color(0xFF8AB8FF)),
    Purple("purple", Color(0xFF6A3FB5), Color(0xFFC6A6FF)),
    Pink("pink", Color(0xFFB4236F), Color(0xFFFF9CC8)),
    ;

    /** This color, at least 3:1 against everything an icon can sit on in [scheme]. */
    fun on(scheme: ColorScheme): Color {
        val isDark = scheme.background.luminance() < 0.5f
        val hue = if (isDark) dark else light
        val away = if (isDark) Color.White else Color.Black
        val surfaces = iconSurfaces(scheme)
        return (0..EASE_STEPS).map { lerp(hue, away, it / EASE_STEPS.toFloat()) }
            .firstOrNull { tone -> surfaces.all { contrastRatio(tone, it) >= MIN_CONTRAST } } ?: away
    }

    companion object {
        internal const val MIN_CONTRAST = 3.0
        private const val EASE_STEPS = 20

        fun fromKey(key: String?): IconColor? = entries.firstOrNull { it.key == key }

        internal fun iconSurfaces(scheme: ColorScheme): List<Color> = listOf(
            scheme.background, scheme.surface, scheme.surfaceVariant,
            scheme.surfaceContainerLowest, scheme.surfaceContainerLow, scheme.surfaceContainer,
            scheme.surfaceContainerHigh, scheme.surfaceContainerHighest,
            scheme.primaryContainer, scheme.secondaryContainer,
        )
    }
}

/** This color in the theme in use. */
@Composable
internal fun IconColor.current(): Color {
    val scheme = MaterialTheme.colorScheme
    return remember(this, scheme) { on(scheme) }
}
