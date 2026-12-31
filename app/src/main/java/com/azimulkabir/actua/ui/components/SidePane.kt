package com.azimulkabir.actua.ui.components

import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import com.azimulkabir.actua.ui.theme.actuaMotion
import kotlin.math.roundToInt

/** The second pane gets a little more than half: what was opened has more in it than the list it came from. */
internal const val PaneShare = 0.54f

/** How much of the width the second pane has taken, for [firstPane] and [SidePane]: it slides in and out. */
@Composable
internal fun animatedPaneShare(open: Boolean): State<Float> =
    animateFloatAsState(if (open) PaneShare else 0f, actuaMotion().spatial(0), label = "paneShare")

/** The list of a screen that shows what was opened from it at its side: all the width that the other pane leaves. */
internal fun Modifier.firstPane(share: State<Float>): Modifier = layout { measurable, constraints ->
    val width = (constraints.maxWidth * (1f - share.value.coerceIn(0f, 1f))).roundToInt()
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(0, 0) }
}

/** What was opened, at the end of the screen. Its own width never changes, so it is not laid out again as it slides. */
private fun Modifier.secondPane(share: State<Float>): Modifier = layout { measurable, constraints ->
    val width = (constraints.maxWidth * PaneShare).roundToInt()
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    val start = (constraints.maxWidth * (1f - share.value.coerceIn(0f, 1f))).roundToInt()
    layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(start, 0) }
}

/** Puts [content] in the second pane while there are [twoPanes]; without them it covers the screen. */
@Composable
internal fun SidePane(twoPanes: Boolean, share: State<Float>, content: @Composable () -> Unit) {
    if (twoPanes) PulledOver(Modifier.secondPane(share), content) else PulledOver(content = content)
}

/** Something that covers part or all of a screen: a back gesture pulls only it away, off what is under it. */
@Composable
internal fun PulledOver(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val preview = remember { BackPreview(scope) }
    CompositionLocalProvider(LocalBackPreview provides preview) {
        Box(modifier.backPreview(preview), propagateMinConstraints = true) { content() }
    }
}
