package com.azimulkabir.actua.ui.theme

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.billing.supporterPerksAvailable
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.data.preferences.SupporterPerks

/** The background of Home's main card, a supporter extra. [key] is stored, so it must not change. */
enum class HeaderArt(val key: String) {
    Plain("plain"),
    Waves("waves"),
    Dots("dots"),
    Circles("circles"),
    Gradient("gradient");

    companion object {
        fun fromKey(key: String?): HeaderArt = entries.firstOrNull { it.key == key } ?: Plain

        /** What is drawn: the stored choice for a supporter, plain for everyone else. The choice itself is kept. */
        fun shown(stored: HeaderArt, perksAvailable: Boolean, isSupporter: Boolean): HeaderArt =
            if (perksAvailable && isSupporter) stored else Plain

        fun shown(context: Context): HeaderArt =
            shown(DisplayPreferences(context).headerArt, supporterPerksAvailable(), SupporterPerks(context).isSupporter)
    }
}

/** The background to draw now, following the setting and the supporter status. */
@Composable
internal fun rememberHeaderArt(): HeaderArt {
    val context = LocalContext.current
    var art by remember(context) { mutableStateOf(HeaderArt.shown(context)) }
    DisposableEffect(context) {
        val update = { art = HeaderArt.shown(context) }
        val stopChoice = DisplayPreferences(context).observeHeaderArt(update)
        val stopStatus = SupporterPerks(context).observe(update)
        onDispose {
            stopChoice()
            stopStatus()
        }
    }
    return art
}

private const val STRONGEST = 0.26f
private const val STEPS = 13

/** How far a background has to stand out from the plain card, as a contrast ratio. */
internal const val VISIBLE_ART = 1.3

/** The transparency of the Classic card's caption, the weakest text on the card. */
internal const val HERO_CAPTION_ALPHA = 0.78f

/**
 * The strongest color of a background on [container]: [accent] mixed in, only as far as [onContainer] text and its
 * softer caption still read at 4.5:1, or as well as they do on the plain card where that is already less. Where that
 * leaves nothing to see, as on a dark card whose accent is as light as its text, the card is shaded away from the text
 * instead, which only makes the text clearer.
 */
internal fun headerArtInk(container: Color, onContainer: Color, accent: Color): Color {
    fun caption(on: Color) = onContainer.copy(alpha = HERO_CAPTION_ALPHA).compositeOver(on)
    val textGoal = minOf(4.5, contrastRatio(onContainer, container))
    val captionGoal = minOf(4.5, contrastRatio(caption(container), container))
    val tinted = (STEPS downTo 0).map { lerp(container, accent, STRONGEST * it / STEPS) }
        .firstOrNull { contrastRatio(onContainer, it) >= textGoal && contrastRatio(caption(it), it) >= captionGoal }
        ?: container
    if (contrastRatio(tinted, container) >= VISIBLE_ART) return tinted
    val away = if (onContainer.luminance() > container.luminance()) Color.Black else Color.White
    val shades = (1..STEPS).map { lerp(container, away, it.toFloat() / STEPS) }
    val shaded = shades.firstOrNull { contrastRatio(it, container) >= VISIBLE_ART } ?: shades.last()
    return maxOf(tinted, shaded, compareBy { contrastRatio(it, container) })
}

/**
 * Draws [art] behind the content. Paths are made once per size, so scrolling only draws them again. It adds nothing to
 * the semantics, so screen readers don't know it is there.
 */
internal fun Modifier.headerArt(art: HeaderArt, container: Color, onContainer: Color, accent: Color): Modifier {
    if (art == HeaderArt.Plain) return this
    val ink = headerArtInk(container, onContainer, accent)
    return drawWithCache {
        when (art) {
            HeaderArt.Plain -> onDrawBehind {}
            HeaderArt.Gradient -> {
                val brush = Brush.linearGradient(listOf(container, ink), Offset.Zero, Offset(size.width, size.height))
                onDrawBehind { drawRect(brush) }
            }
            HeaderArt.Waves -> {
                val waves = listOf(0.42f, 0.6f, 0.78f).mapIndexed { index, top -> wave(size, top, shift = index * 0.31f) }
                onDrawBehind {
                    waves.forEachIndexed { index, path -> drawPath(path, lerp(container, ink, (index + 1f) / waves.size)) }
                }
            }
            HeaderArt.Dots -> {
                val dots = dots(size, gap = 18.dp.toPx(), smallest = 1.dp.toPx(), largest = 4.5.dp.toPx())
                onDrawBehind { drawPath(dots, ink) }
            }
            HeaderArt.Circles -> {
                val unit = minOf(size.width, size.height * 2.4f)
                onDrawBehind {
                    drawCircle(lerp(container, ink, 0.45f), unit * 0.46f, Offset(size.width - unit * 0.1f, size.height * 0.05f))
                    drawCircle(lerp(container, ink, 0.72f), unit * 0.3f, Offset(size.width - unit * 0.02f, size.height * 0.1f))
                    drawCircle(ink, unit * 0.16f, Offset(size.width, size.height * 0.08f))
                    drawCircle(lerp(container, ink, 0.55f), unit * 0.2f, Offset(unit * 0.05f, size.height * 1.1f))
                }
            }
        }
    }
}

/** One wave over the width, from [top] of the height down to the bottom edge. */
private fun wave(size: Size, top: Float, shift: Float): Path = Path().apply {
    val y = size.height * top
    val swell = size.height * 0.14f
    val length = size.width / 1.5f
    moveTo(-length * shift, y)
    var x = -length * shift
    while (x < size.width) {
        cubicTo(x + length * 0.25f, y - swell, x + length * 0.25f, y - swell, x + length * 0.5f, y)
        cubicTo(x + length * 0.75f, y + swell, x + length * 0.75f, y + swell, x + length, y)
        x += length
    }
    lineTo(x, size.height)
    lineTo(-length * shift, size.height)
    close()
}

/** A grid of dots that grow towards the top end corner, as one path. */
private fun dots(size: Size, gap: Float, smallest: Float, largest: Float): Path = Path().apply {
    var y = gap / 2f
    while (y < size.height) {
        var x = gap / 2f
        while (x < size.width) {
            val near = ((x / size.width) + (1f - y / size.height)) / 2f
            addOval(Rect(Offset(x, y), smallest + (largest - smallest) * near * near))
            x += gap
        }
        y += gap
    }
}
