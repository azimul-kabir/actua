package com.azimulkabir.actua.ui.navigation

import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.components.LocalOpenedElements
import com.azimulkabir.actua.ui.components.LocalScreenVisibility
import com.azimulkabir.actua.ui.components.LocalSharedScreens
import com.azimulkabir.actua.ui.components.OpenedElements
import com.azimulkabir.actua.ui.components.accountElement
import com.azimulkabir.actua.ui.components.sharedContainer
import com.azimulkabir.actua.ui.components.transactionElement
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import kotlinx.coroutines.launch

/** How far a back gesture has pulled the open screen away. */
@Stable
internal class BackPreview {
    val progress = Animatable(0f)
    var fromLeftEdge by mutableStateOf(true)
}

/**
 * [BackHandler] for the main navigation. In Expressive the open screen follows the back gesture through [preview]
 * and springs back when the gesture is let go early.
 */
@Composable
internal fun ScreenBackHandler(preview: BackPreview, enabled: Boolean, onBack: () -> Unit) {
    val expressive = isExpressive()
    val motion = actuaMotion()
    val scope = rememberCoroutineScope()
    // Both stay registered: a handler added when the design is switched would come after those of the open screen.
    BackHandler(enabled = enabled && !expressive, onBack = onBack)
    PredictiveBackHandler(enabled = enabled && expressive) { events ->
        try {
            events.collect { event ->
                preview.fromLeftEdge = event.swipeEdge == BackEventCompat.EDGE_LEFT
                preview.progress.snapTo(event.progress)
            }
            onBack()
        } finally {
            scope.launch { preview.progress.animateTo(0f, motion.spatial(0)) }
        }
    }
}

/** Shrinks and rounds the open screen towards the edge opposite the back gesture. */
private fun Modifier.backPreview(preview: BackPreview): Modifier = graphicsLayer {
    val progress = preview.progress.value.coerceIn(0f, 1f)
    if (progress == 0f) return@graphicsLayer
    val scale = 1f - 0.1f * progress
    scaleX = scale
    scaleY = scale
    val direction = if (preview.fromLeftEdge) 1f else -1f
    translationX = direction * (size.width * (1f - scale) / 2f - 8.dp.toPx() * progress)
    shape = RoundedCornerShape(32.dp * progress)
    clip = true
}

/**
 * [AnimatedContent] for the main navigation. In Expressive the row a screen was opened from grows into it, and
 * the open screen follows the back gesture.
 */
@Composable
internal fun <S> AnimatedScreens(
    targetState: S,
    contentKey: (S) -> Any?,
    transitionSpec: AnimatedContentTransitionScope<S>.() -> ContentTransform,
    label: String,
    opened: OpenedElements,
    preview: BackPreview,
    content: @Composable AnimatedContentScope.(S) -> Unit,
) {
    val screens by rememberUpdatedState<@Composable () -> Unit> {
        AnimatedContent(
            targetState = targetState,
            contentKey = contentKey,
            transitionSpec = transitionSpec,
            label = label,
            content = content,
        )
    }
    // Moved rather than built again when the design is switched, so the open screen keeps its place.
    val movable = remember { movableContentOf { screens() } }
    if (isExpressive()) {
        SharedTransitionLayout(Modifier.backPreview(preview)) {
            CompositionLocalProvider(LocalSharedScreens provides this, LocalOpenedElements provides opened) { movable() }
        }
    } else {
        movable()
    }
}

/** One screen of [AnimatedScreens] with its saved state. [detail] says which row, if any, it grows out of. */
@Composable
internal fun AnimatedContentScope.NavigationScreen(
    stateKey: String,
    stateHolder: SaveableStateHolder,
    detail: DetailDestination,
    opened: OpenedElements,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalScreenVisibility provides this) {
        val container = when (detail) {
            DetailDestination.EditTransaction -> opened.transaction?.let(::transactionElement)
            DetailDestination.Transactions -> opened.account?.let(::accountElement)
            else -> null
        }
        val covers = isExpressive() && (container != null || detail == DetailDestination.EditTransaction)
        Box(
            Modifier.sharedContainer(container, RoundedCornerShape(28.dp))
                .then(if (covers) Modifier.background(MaterialTheme.colorScheme.background) else Modifier),
            propagateMinConstraints = true,
        ) { stateHolder.SaveableStateProvider(stateKey, content) }
    }
}
