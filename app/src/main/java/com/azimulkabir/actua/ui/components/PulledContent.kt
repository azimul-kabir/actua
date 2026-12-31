package com.azimulkabir.actua.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * [AnimatedContent] that can show the screen Back leads to behind the open one while a back gesture pulls it away.
 * [preview] says which one; it is the same screen that stays when Back is confirmed, so nothing is drawn anew then.
 *
 * With [drawsPull] off, [content] applies [pulledScreen] itself.
 */
@Composable
internal fun <S : Any> PulledContent(
    targetState: S,
    preview: BackPreview,
    transitionSpec: AnimatedContentTransitionScope<S>.() -> ContentTransform,
    label: String,
    modifier: Modifier = Modifier,
    contentKey: (S) -> Any? = { it },
    drawsPull: Boolean = true,
    content: @Composable AnimatedContentScope.(S) -> Unit,
) {
    val state = remember { SeekableTransitionState(targetState) }
    val order = remember { ScreenOrder() }
    @Suppress("UNCHECKED_CAST")
    val behind = preview.behind as S?
    // Set before the new screen is composed, which is when its place behind the open one is decided.
    if (behind != null && state.currentState == targetState) {
        order.pulled = contentKey(targetState) to contentKey(behind)
    }
    LaunchedEffect(targetState, behind) {
        if (behind != null && state.currentState == targetState) {
            // The gesture moves the open screen itself; the change between the two waits at its start.
            state.seekTo(0f, behind)
            return@LaunchedEffect
        }
        preview.ready = false
        val letGo = !preview.leaving && order.pulled?.first == contentKey(targetState)
        if (letGo && state.currentState == targetState) state.snapTo(targetState)
        else if (state.targetState != targetState || state.currentState != targetState) state.animateTo(targetState)
        order.pulled = null
        preview.settle()
        preview.ready = true
    }
    rememberTransition(state, label).AnimatedContent(
        modifier = modifier,
        contentKey = contentKey,
        transitionSpec = {
            val from = contentKey(this.initialState)
            // Named in full: without "this" it would be the parameter above.
            val to = contentKey(this.targetState)
            val spec = transitionSpec()
            if (order.pulled == from to to) {
                val layer = order.place(to, order.layerOf(from) - 1f)
                ContentTransform(EnterTransition.None, spec.initialContentExit, layer, spec.sizeTransform)
            } else {
                spec.apply { targetContentZIndex = order.place(to, order.layerOf(from)) }
            }
        },
    ) { shown ->
        if (drawsPull) {
            Box(Modifier.pulledScreen(preview, this), propagateMinConstraints = true) { content(shown) }
        } else {
            content(shown)
        }
    }
}

/** Which screens are drawn over which. A screen arrives on top, except the one that a back gesture uncovers. */
private class ScreenOrder {
    private val layers = mutableMapOf<Any?, Float>()

    /** The open screen and the one behind it, from the start of a back gesture until the change is over. */
    var pulled: Pair<Any?, Any?>? = null

    fun layerOf(screen: Any?): Float = layers[screen] ?: 0f

    fun place(screen: Any?, layer: Float): Float {
        layers[screen] = layer
        return layer
    }
}
