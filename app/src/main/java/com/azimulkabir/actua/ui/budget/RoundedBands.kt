package com.azimulkabir.actua.ui.budget

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.components.GroupPosition
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import com.azimulkabir.actua.ui.theme.isFlatLayout

/*
 * The edge-to-edge Budget table in Expressive: every group is one full-width block with round corners at its ends,
 * over a tinted page. Rows keep their height and columns. The Flat layout keeps square bands.
 */

/** Corners at the ends of a block. */
internal val BandOuterCorner = 22.dp

/** Corners where a header meets its rows, or the summary its banners. */
internal val BandInnerCorner = 6.dp

/** The gap inside a block, between a header and its rows. */
internal val BandGap = 2.dp

/** The gap above a block. */
internal val BandGroupGap = 7.dp

@Immutable
internal data class RoundedBands(
    val page: Color,
    val header: Color,
    val row: Color,
    /** The Favorites filter lists rows with no group headers, so the first row starts the block. */
    val headerless: Boolean,
)

/** Set while the table draws rounded blocks; null for cards, square bands and the Plan view. */
internal val LocalRoundedBands = compositionLocalOf<RoundedBands?> { null }

/** The blocks' colors when the table is [edgeToEdge]. Rows are lighter than the page in both light and dark themes. */
@Composable
internal fun rememberRoundedBands(edgeToEdge: Boolean, headerless: Boolean): RoundedBands? {
    if (!edgeToEdge || !isExpressive() || isFlatLayout()) return null
    val colors = MaterialTheme.colorScheme
    return remember(colors, headerless) {
        if (colors.background.luminance() > 0.5f) {
            RoundedBands(colors.surfaceContainer, colors.surfaceContainerHighest, colors.background, headerless)
        } else {
            RoundedBands(colors.background, colors.surfaceContainerHighest, colors.surfaceContainer, headerless)
        }
    }
}

/** What the Budget list is drawn on. */
@Composable
internal fun budgetPageColor(): Color = LocalRoundedBands.current?.page ?: MaterialTheme.colorScheme.background

/**
 * Tints the page behind rounded blocks, up to the top of the screen: the scaffold pads this page below the status bar.
 * While a page without the tint is open over it ([covered]), the status bar takes that page's color.
 */
@Composable
internal fun Modifier.budgetPage(covered: Boolean): Modifier {
    val page = LocalRoundedBands.current?.page ?: return this
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current).toFloat()
    val behindStatusBar by animateColorAsState(
        if (covered) MaterialTheme.colorScheme.background else page,
        actuaMotion().effects(0),
        label = "budgetStatusBar",
    )
    return drawBehind {
        drawRect(page)
        drawRect(behindStatusBar, Offset(0f, -statusBar), Size(size.width, statusBar))
    }
}

/** The corners of a category row; the header above it, if any, carries the block's top corners. */
@Composable
internal fun bandRowShape(position: GroupPosition): Shape {
    val top = when {
        !position.isFirst -> 0.dp
        LocalRoundedBands.current?.headerless == true -> BandOuterCorner
        else -> BandInnerCorner
    }
    val bottom = if (position.isLast) BandOuterCorner else 0.dp
    return RoundedCornerShape(top, top, bottom, bottom)
}

/** Whether a band is the [first] and [last] of the summary block at the top of the list. */
internal data class BandPlace(val first: Boolean, val last: Boolean)

/** The shape of the summary or a banner: a card, a square band, or part of a rounded block. */
@Composable
internal fun budgetBandShape(place: BandPlace): Shape {
    if (LocalRoundedBands.current == null) return if (budgetSurfacesFlat()) RectangleShape else MaterialTheme.shapes.large
    val top = if (place.first) BandOuterCorner else BandInnerCorner
    val bottom = if (place.last) BandOuterCorner else BandInnerCorner
    return RoundedCornerShape(top, top, bottom, bottom)
}

@Composable
internal fun Modifier.budgetBandMargins(place: BandPlace): Modifier = when {
    LocalRoundedBands.current != null -> padding(top = if (place.first) Spacing.xs else BandGap)
    budgetSurfacesFlat() -> this
    else -> padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.xs)
}

private val MonthSlide: Dp = 48.dp

/** In Expressive the list slides in from the side of the month it moved to. */
@Composable
internal fun Modifier.slidesInOnMonthChange(month: String): Modifier {
    if (!isExpressive()) return this
    val spec = actuaMotion().spatial<Float>(0, MotionSpeed.Default)
    val from = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(month) }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    LaunchedEffect(month) {
        if (month != shown) {
            // Months are yyyy-MM, so they sort as text.
            from.snapTo(if (month > shown) direction else -direction)
            shown = month
        }
        from.animateTo(0f, spec)
    }
    return graphicsLayer {
        translationX = from.value * MonthSlide.toPx()
        alpha = 1f - kotlin.math.abs(from.value).coerceIn(0f, 1f) * 0.6f
    }
}
