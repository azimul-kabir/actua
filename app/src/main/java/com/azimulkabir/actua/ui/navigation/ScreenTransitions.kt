package com.azimulkabir.actua.ui.navigation

import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.components.LocalOpenedElements
import com.azimulkabir.actua.ui.components.LocalScreenVisibility
import com.azimulkabir.actua.ui.components.LocalSharedScreens
import com.azimulkabir.actua.ui.components.OpenedElements
import com.azimulkabir.actua.ui.components.accountElement
import com.azimulkabir.actua.ui.components.sharedContainer
import com.azimulkabir.actua.ui.components.transactionElement
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import kotlinx.coroutines.launch

/** The second pane gets a little more than half: registers have more in a row than the list of accounts. */
private const val PaneShare = 0.54f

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
 * One screen of the main navigation. [register] is set when it is an account's register in a pane of its own: the
 * account's name, or empty for all accounts.
 */
internal data class ShownScreen(
    val detail: DetailDestination,
    val destination: MainDestination,
    val automationCategory: String? = null,
    val register: String? = null,
)

/**
 * [AnimatedContent] for the main navigation. In Expressive the row a screen was opened from grows into it, and
 * the open screen follows the back gesture. [pane] is a second screen to show beside the first, or null.
 */
@Composable
internal fun <S : Any> AnimatedScreens(
    targetState: S,
    contentKey: (S) -> Any?,
    transitionSpec: AnimatedContentTransitionScope<S>.() -> ContentTransform,
    label: String,
    opened: OpenedElements,
    preview: BackPreview,
    pane: S? = null,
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
        Row(Modifier.fillMaxSize()) {
            // A back gesture closes the pane while there is one, so the pane is what follows it.
            SharedTransitionLayout(Modifier.weight(1f).then(if (pane == null) Modifier.backPreview(preview) else Modifier)) {
                CompositionLocalProvider(LocalSharedScreens provides this, LocalOpenedElements provides opened) { movable() }
            }
            ScreenPane(pane, contentKey, preview, content)
        }
    } else {
        movable()
    }
}

/** The second pane: it slides in from the end, and fades from one [screen] to the next. */
@Composable
private fun <S : Any> RowScope.ScreenPane(
    screen: S?,
    contentKey: (S) -> Any?,
    preview: BackPreview,
    content: @Composable AnimatedContentScope.(S) -> Unit,
) {
    val motion = actuaMotion()
    // Kept while the pane closes, so it doesn't empty on its way out.
    var last by remember { mutableStateOf(screen) }
    if (screen != null && screen != last) last = screen
    AnimatedVisibility(
        visible = screen != null,
        enter = expandHorizontally(motion.spatial(0), expandFrom = Alignment.Start) + fadeIn(motion.effects(0)),
        exit = shrinkHorizontally(motion.effects(0, MotionSpeed.Fast), shrinkTowards = Alignment.Start) +
            fadeOut(motion.effects(0, MotionSpeed.Fast)),
    ) {
        val shown = last ?: return@AnimatedVisibility
        AnimatedContent(
            targetState = shown,
            contentKey = contentKey,
            transitionSpec = { motion.screenSwitch() },
            label = "Second pane",
            modifier = Modifier.fillMaxWidth(PaneShare).fillMaxHeight().testTag("secondPane").backPreview(preview),
            content = content,
        )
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
