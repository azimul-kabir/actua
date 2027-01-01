package com.azimulkabir.actua.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuOpen
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailItemDefaults
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.ui.components.ActuaIconButton as IconButton
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Material's medium width: tablets, unfolded foldables and large windows. */
private val RailMinWidth = 600.dp
/** The rail's button and five tabs need this much, which leaves out phones on their side. */
private val RailMinHeight = 600.dp

/** Whether a window this size has room for the tabs in a rail at the side. */
internal fun fitsNavigationRail(width: Dp, height: Dp): Boolean = width >= RailMinWidth && height >= RailMinHeight

/**
 * The length of [pixels] at the phone's own density, for choosing a layout. Actua's Display size is left out: it changes
 * how large things are drawn, not whether the window gets a phone's or a tablet's layout.
 */
internal fun layoutLength(pixels: Int, phoneDensityDpi: Int): Dp = (pixels * 160f / phoneDensityDpi).dp

@Composable
private fun layoutWindowSize(): DpSize {
    val context = LocalContext.current
    val displaySize = remember(context) { DisplayPreferences(context).displaySize }
    val phoneDensity = displaySize.phoneDensity(
        drawnDensityDpi = (LocalDensity.current.density * 160).roundToInt(),
        // Only activities are scaled, so the application still has the phone's density.
        applicationDensityDpi = context.applicationContext.resources.configuration.densityDpi,
    )
    val window = LocalWindowInfo.current.containerSize
    return DpSize(layoutLength(window.width, phoneDensity), layoutLength(window.height, phoneDensity))
}

/** Whether the tabs are in a rail at the side instead of a bar at the bottom. Classic always has the bar. */
@Composable
internal fun usesNavigationRail(): Boolean {
    if (!isExpressive()) return false
    val window = layoutWindowSize()
    return fitsNavigationRail(window.width, window.height)
}

/** Material's expanded width, from which there is room for two screens side by side. */
private val TwoPaneMinWidth = 840.dp

internal fun fitsTwoPanes(width: Dp, height: Dp): Boolean = width >= TwoPaneMinWidth && fitsNavigationRail(width, height)

/** Whether a list and what was opened from it are shown side by side. Classic always shows one at a time. */
@Composable
internal fun usesTwoPanes(): Boolean {
    if (!isExpressive()) return false
    val window = layoutWindowSize()
    return fitsTwoPanes(window.width, window.height)
}

/** Whether Manage and [detail] fit side by side: not what fills the window on its own, or leads away from Manage. */
internal fun opensBesideManage(detail: DetailDestination): Boolean = when (detail) {
    DetailDestination.Main,
    DetailDestination.Reports,
    DetailDestination.Transactions,
    DetailDestination.EditTransaction,
    DetailDestination.Search,
    DetailDestination.BudgetAutomation -> false
    else -> true
}

/** What a tab in the rail needs to know about the rail around it. */
internal class NavigationRailScope(val expanded: Boolean)

/**
 * Puts [content] beside the navigation rail while [railVisible]. The content keeps its place in the composition either
 * way, so unfolding or resizing the window doesn't lose anything on screen.
 */
@Composable
internal fun BesideNavigationRail(
    railVisible: Boolean,
    tabs: @Composable BottomTabBarScope.() -> Unit,
    content: @Composable () -> Unit,
) {
    val motion = actuaMotion()
    val startInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Start)
    Row(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = railVisible,
            enter = expandHorizontally(motion.spatial(0), expandFrom = Alignment.End),
            exit = shrinkHorizontally(motion.effects(0, MotionSpeed.Fast), shrinkTowards = Alignment.End),
        ) {
            ActuaNavigationRail(startInsets, tabs)
        }
        // The rail already keeps clear of the bars on its side.
        Box(Modifier.weight(1f).fillMaxHeight().then(if (railVisible) Modifier.consumeWindowInsets(startInsets) else Modifier)) {
            content()
        }
    }
}

@Composable
private fun ActuaNavigationRail(startInsets: WindowInsets, tabs: @Composable BottomTabBarScope.() -> Unit) {
    val state = rememberWideNavigationRailState()
    val scope = rememberCoroutineScope()
    val expanded = state.targetValue == WideNavigationRailValue.Expanded
    val density = LocalDensity.current
    // The labels stop growing where the tab bar's do, so the tabs always fit.
    CompositionLocalProvider(LocalDensity provides Density(density.density, minOf(density.fontScale, MaxLabelFontScale))) {
        WideNavigationRail(
            modifier = Modifier.testTag("navigationRail"),
            state = state,
            colors = WideNavigationRailDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
            windowInsets = startInsets.union(WindowInsets.systemBars.only(WindowInsetsSides.Vertical)),
            header = {
                IconButton(
                    onClick = { scope.launch { state.toggle() } },
                    // Lines up with the icons of the tabs below.
                    modifier = Modifier.padding(start = 24.dp).testTag("navigationRailToggle"),
                ) {
                    Icon(
                        if (expanded) Icons.AutoMirrored.Outlined.MenuOpen else Icons.Outlined.Menu,
                        contentDescription = stringResource(
                            if (expanded) R.string.navigation_rail_collapse else R.string.navigation_rail_expand,
                        ),
                    )
                }
            },
        ) {
            BottomTabBarScope(row = null, rail = NavigationRailScope(expanded)).tabs()
        }
    }
}

/** One tab in the rail: the icon over its label, or beside it once the rail is expanded. */
@Composable
internal fun NavigationRailTab(
    rail: NavigationRailScope,
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: (@Composable () -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    WideNavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = icon,
        label = label,
        railExpanded = rail.expanded,
        colors = WideNavigationRailItemDefaults.colors(
            selectedIconColor = colors.onPrimary,
            selectedTextColorTopIconPosition = colors.onSurface,
            selectedTextColorStartIconPosition = colors.onPrimary,
            selectedIndicatorColor = colors.primary,
        ),
    )
}
