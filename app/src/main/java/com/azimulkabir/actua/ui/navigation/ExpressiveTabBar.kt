package com.azimulkabir.actua.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarHorizontalFabPosition
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import com.azimulkabir.actua.ui.theme.isFlatLayout
import com.azimulkabir.actua.ui.theme.layoutAwareShape
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val BarHeight = 64.dp
/** Material reserves this much height for a toolbar with a button beside it, centering the bar in it. */
private val BarHeightWithButton = 80.dp
private val ButtonAndGap = 56.dp + 8.dp
private val IndicatorWidth = 56.dp
private val IndicatorHeight = 32.dp
private val IconTopWithLabel = 6.dp
private val IconTopAlone = (BarHeight - IndicatorHeight) / 2
private val MinTabWidth = 48.dp

/** How wide the tabs of the Expressive floating bar are, and which of them show their labels. */
internal data class TabWidths(val closed: Dp, val open: Dp, val sideMargin: Dp, val edgePadding: Dp, val labels: TabLabels) {
    fun total(tabCount: Int): Dp = if (tabCount == 0) 0.dp else closed * (tabCount - 1) + open
}

internal enum class TabLabels { All, OpenTabOnly, None }

/**
 * Fits [tabCount] tabs into [barWidth], less the button when there is one. With five tabs, or where the labels
 * don't fit, only the open tab keeps its label and takes the spare width. Tabs never get narrower than 48 dp:
 * past that the bar gives up its own margins.
 */
internal fun tabWidths(barWidth: Dp, tabCount: Int, hasButton: Boolean, showLabels: Boolean, fontScale: Float): TabWidths {
    val inner = barWidth - if (hasButton) ButtonAndGap else 0.dp
    val tight = (inner - 24.dp) < MinTabWidth * tabCount
    val margin = if (tight) 4.dp else 8.dp
    val edge = 4.dp
    val available = inner - (margin + edge) * 2
    val even = available / tabCount.coerceAtLeast(1)
    val labels = when {
        !showLabels -> TabLabels.None
        tabCount < 5 && even >= 68.dp * fontScale.coerceAtLeast(1f) -> TabLabels.All
        else -> TabLabels.OpenTabOnly
    }
    if (labels != TabLabels.OpenTabOnly) {
        val width = even.coerceIn(MinTabWidth, 96.dp)
        return TabWidths(width, width, margin, edge, labels)
    }
    val closed = (available / (tabCount + 0.6f)).coerceIn(MinTabWidth, 72.dp)
    val open = (available - closed * (tabCount - 1)).coerceIn(MinTabWidth, 104.dp)
    return TabWidths(closed, open, margin, edge, labels)
}

/** What a tab of the bar needs to know about the bar around it. */
internal class ExpressiveBarState(val widths: TabWidths, private val position: () -> Float) {
    /** 1 for the open tab, 0 for the others, and in between while the bar moves from one to the next. */
    fun openness(index: Int): Float = (1f - abs(index - position())).coerceIn(0f, 1f)
}

/**
 * Material's floating toolbar holding the tabs, with [button] beside it. It is always solid. The indicator slides
 * to the tab that opens and stretches on the way.
 */
@Composable
internal fun ExpressiveFloatingBar(
    selectedIndex: Int,
    tabCount: Int,
    showLabels: Boolean,
    fontScale: Float,
    modifier: Modifier = Modifier,
    button: (@Composable () -> Unit)? = null,
    buttonAtStart: Boolean = false,
    content: @Composable BottomTabBarScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.Center,
    ) {
        val widths = remember(maxWidth, tabCount, button != null, showLabels, fontScale) {
            tabWidths(maxWidth, tabCount, button != null, showLabels, fontScale)
        }
        val colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            toolbarContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val shape = layoutAwareShape(BarHeight / 2)
        val elevation = if (isFlatLayout()) 0.dp else 6.dp
        val padding = PaddingValues(horizontal = widths.edgePadding)
        val tabs = @Composable { ExpressiveTabs(selectedIndex, tabCount, widths, content) }
        if (button != null) {
            HorizontalFloatingToolbar(
                expanded = true,
                floatingActionButton = button,
                modifier = Modifier.padding(horizontal = widths.sideMargin),
                colors = colors,
                contentPadding = padding,
                shape = shape,
                floatingActionButtonPosition =
                    if (buttonAtStart) FloatingToolbarHorizontalFabPosition.Start else FloatingToolbarHorizontalFabPosition.End,
                expandedShadowElevation = elevation,
                collapsedShadowElevation = elevation,
            ) { tabs() }
        } else {
            HorizontalFloatingToolbar(
                expanded = true,
                modifier = Modifier.padding(horizontal = widths.sideMargin, vertical = (BarHeightWithButton - BarHeight) / 2),
                colors = colors,
                contentPadding = padding,
                shape = shape,
                expandedShadowElevation = elevation,
                collapsedShadowElevation = elevation,
            ) { tabs() }
        }
    }
}

@Composable
private fun ExpressiveTabs(
    selectedIndex: Int,
    tabCount: Int,
    widths: TabWidths,
    content: @Composable BottomTabBarScope.() -> Unit,
) {
    val motion = actuaMotion()
    // The indicator's two edges follow at different speeds, which is what stretches it.
    val lead by animateFloatAsState(selectedIndex.toFloat(), motion.spatial(0, MotionSpeed.Fast), label = "tabLead")
    val trail by animateFloatAsState(selectedIndex.toFloat(), motion.spatial(0, MotionSpeed.Default), label = "tabTrail")
    val state = remember(widths) { ExpressiveBarState(widths) { lead } }
    val indicatorColor = MaterialTheme.colorScheme.primary
    val indicatorShape = layoutAwareShape(IndicatorHeight / 2)
    val iconTop = if (widths.labels == TabLabels.None) IconTopAlone else IconTopWithLabel
    Box(
        Modifier
            .width(widths.total(tabCount))
            .height(BarHeight)
            .drawBehind {
                if (tabCount == 0 || selectedIndex < 0) return@drawBehind
                val half = IndicatorWidth.coerceAtMost(widths.open).toPx() / 2
                fun center(position: Float) = widths.closed.toPx() * position + widths.open.toPx() / 2
                val start = center(min(lead, trail)) - half
                val end = center(max(lead, trail)) + half
                val size = Size(end - start, IndicatorHeight.toPx())
                val left = if (layoutDirection == LayoutDirection.Rtl) this.size.width - end else start
                translate(left, iconTop.toPx()) {
                    drawOutline(indicatorShape.createOutline(size, layoutDirection, this), indicatorColor)
                }
            },
    ) {
        Row(Modifier.fillMaxHeight().selectableGroup()) { BottomTabBarScope(row = null, bar = state).content() }
    }
}

/** One tab: its icon sits on the bar's indicator while it is open, with the label below. */
@Composable
internal fun ExpressiveTab(
    bar: ExpressiveBarState,
    index: Int,
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: (@Composable () -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val openness = bar.openness(index)
    val widths = bar.widths
    val labelShown = when (widths.labels) {
        TabLabels.All -> 1f
        TabLabels.OpenTabOnly -> openness
        TabLabels.None -> 0f
    }
    val width = lerp(widths.closed, widths.open, openness)
    Box(
        Modifier
            .width(width)
            .fillMaxHeight()
            .selectable(selected = selected, onClick = onClick, role = Role.Tab, interactionSource = interaction, indication = null),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            Modifier
                .offset(y = lerp(IconTopAlone, IconTopWithLabel, labelShown))
                .size(IndicatorWidth.coerceAtMost(width), IndicatorHeight)
                .clip(layoutAwareShape(IndicatorHeight / 2))
                .indication(interaction, ripple()),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides lerp(colors.onSurfaceVariant, colors.onPrimary, openness)) { icon() }
        }
        if (label != null && labelShown > 0f) {
            Box(Modifier.offset(y = IconTopWithLabel + IndicatorHeight + 1.dp).alpha(labelShown)) {
                CompositionLocalProvider(LocalContentColor provides if (selected) colors.onSurface else colors.onSurfaceVariant) { label() }
            }
        }
    }
}

/** The + beside the Expressive floating bar. */
@Composable
internal fun ExpressiveAddButton(onClick: () -> Unit, contentDescription: String) {
    FloatingToolbarDefaults.StandardFloatingActionButton(
        onClick = onClick,
        modifier = Modifier.testTag("transactionFab").semantics { this.contentDescription = contentDescription },
        shape = layoutAwareShape(16.dp),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) { Icon(Icons.Outlined.Add, contentDescription = null) }
}

/** How the tab bar comes back after scrolling: with a spring in Expressive, and Compose's own in Classic. */
@Composable
internal fun tabBarEnter(): EnterTransition {
    if (!isExpressive()) return slideInVertically { it } + expandVertically()
    val motion = actuaMotion()
    return slideInVertically(motion.spatial(0)) { it } + expandVertically(motion.effects(0))
}

/** The reverse of [tabBarEnter]. */
@Composable
internal fun tabBarExit(): ExitTransition {
    if (!isExpressive()) return slideOutVertically { it } + shrinkVertically()
    val motion = actuaMotion()
    return slideOutVertically(motion.effects(0)) { it } + shrinkVertically(motion.effects(0))
}
