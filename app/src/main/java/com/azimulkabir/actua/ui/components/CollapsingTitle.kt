@file:OptIn(ExperimentalMaterial3Api::class)

package com.azimulkabir.actua.ui.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive

/** How far a main tab's large title has collapsed. */
@Stable
class CollapsingTitleState internal constructor(
    internal val behavior: TopAppBarScrollBehavior,
    private val spec: AnimationSpec<Float>,
) {
    /**
     * Opens the title before a pull to refresh starts. The refresh box sits inside the page, so it would otherwise
     * take the whole pull and leave the title small.
     */
    internal val openBeforeRefresh = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (available.y <= 0f) return Offset.Zero
            val bar = behavior.state
            val before = bar.heightOffset
            bar.heightOffset = (before + available.y).coerceAtMost(0f)
            return Offset(0f, bar.heightOffset - before)
        }
    }

    /** Opens the title again, for a tap on the tab that is already open. */
    suspend fun expand() {
        val bar = behavior.state
        bar.contentOffset = 0f
        animate(bar.heightOffset, 0f, animationSpec = spec) { value, _ -> bar.heightOffset = value.coerceAtMost(0f) }
    }
}

/** The title above the page being drawn, or null where there is none; see [CollapsingTitleState.openBeforeRefresh]. */
internal val LocalCollapsingTitle = compositionLocalOf<CollapsingTitleState?> { null }

@Composable
fun rememberCollapsingTitleState(): CollapsingTitleState {
    val behavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val spec = actuaMotion().effects<Float>(220)
    return remember(behavior, spec) { CollapsingTitleState(behavior, spec) }
}

/**
 * A main tab in Expressive: a large title that shrinks into a small bar as [content] scrolls. The status bar is
 * already cleared by the app's scaffold.
 */
@Composable
fun CollapsingTitlePage(
    title: String,
    state: CollapsingTitleState,
    modifier: Modifier = Modifier,
    subtitle: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    // Material's heights are fixed, so make room for larger text.
    val extraText = (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)
    Column(modifier.fillMaxSize().nestedScroll(state.behavior.nestedScrollConnection)) {
        MediumFlexibleTopAppBar(
            title = {
                Text(
                    title,
                    Modifier.semantics { heading() },
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            subtitle = subtitle,
            // Ends where the page's content ends: the bar itself already leaves 4dp.
            actions = {
                Row(
                    Modifier.padding(end = Spacing.screenHorizontal - Spacing.xs),
                    horizontalArrangement = topBarButtonSpacing(),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            },
            collapsedHeight = TopAppBarDefaults.MediumAppBarCollapsedHeight + 32.dp * extraText,
            expandedHeight = 80.dp * extraText +
                if (subtitle != null) TopAppBarDefaults.MediumFlexibleAppBarWithSubtitleExpandedHeight
                else TopAppBarDefaults.MediumFlexibleAppBarWithoutSubtitleExpandedHeight,
            windowInsets = WindowInsets(0),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                // The strip behind the status bar belongs to the scaffold, so a tint here would stop short of it.
                scrolledContainerColor = MaterialTheme.colorScheme.background,
            ),
            scrollBehavior = state.behavior,
        )
        CompositionLocalProvider(LocalCollapsingTitle provides state) { content() }
    }
}

/**
 * A screen under its title: [CollapsingTitlePage] for a main tab in Expressive, and [ActuaScreenHeader] in Classic
 * and wherever there is a way back ([onBack]).
 */
@Composable
fun ActuaTabPage(
    title: String,
    titleState: CollapsingTitleState,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    titleEmoji: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    if (isExpressive() && onBack == null) {
        CollapsingTitlePage(title, titleState, modifier, actions = actions) { Column(content = content) }
        return
    }
    Column(modifier.fillMaxSize()) {
        // The header itself leaves 8dp; the buttons' backgrounds end where the page's content ends, as on the main tabs.
        val actionsEnd = if (isExpressive()) Spacing.screenHorizontal - Spacing.sm else Spacing.none
        ActuaScreenHeader(title = title, modifier = Modifier.padding(end = actionsEnd), onBack = onBack, titleEmoji = titleEmoji, actions = actions)
        content()
    }
}
