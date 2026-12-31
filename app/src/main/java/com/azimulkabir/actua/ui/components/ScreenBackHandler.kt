package com.azimulkabir.actua.ui.components

import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.ActuaMotion
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * How far a back gesture has pulled the open screen away, and the screen that shows [behind] it meanwhile. [scope]
 * outlives the screens, so that the spring back doesn't stop halfway when the screen that took the gesture has gone.
 */
@Stable
internal class BackPreview(val scope: CoroutineScope? = null) {
    val progress = Animatable(0f)
    var fromLeftEdge by mutableStateOf(true)

    /** How much the screen behind is darkened, from 0 to 1. */
    val dim = Animatable(0f)

    /** The screen to draw behind the open one, or null when it isn't known or no gesture is going on. */
    var behind by mutableStateOf<Any?>(null)
        private set

    /** Back was confirmed: the pulled screen stays as it was let go until it has left. */
    var leaving by mutableStateOf(false)
        private set

    /** Whether one screen is being drawn behind another, during a gesture or right after it. */
    val showsBoth: Boolean get() = behind != null || leaving

    /** Set by [PulledContent] while no screen change is going on, the only time one can be drawn behind. */
    var ready = false

    /** Where Back leads from the open screen, or null when it isn't known. Set by the main navigation. */
    var screenBehind: () -> Any? = { null }

    fun begin(screen: Any?) {
        leaving = false
        behind = screen.takeIf { ready }
    }

    suspend fun follow(event: BackEventCompat) {
        fromLeftEdge = event.swipeEdge == BackEventCompat.EDGE_LEFT
        progress.snapTo(event.progress)
        dim.snapTo(event.progress)
    }

    /** The gesture is over: Back was [confirmed], or the open screen springs back into place. */
    fun end(confirmed: Boolean, motion: ActuaMotion, scope: CoroutineScope) {
        scope.launch { dim.animateTo(0f, motion.effects(0)) }
        if (confirmed && behind != null) {
            leaving = true
            behind = null
        } else {
            scope.launch {
                progress.animateTo(0f, motion.spatial(0))
                behind = null
            }
        }
    }

    /** The change of screen is over. */
    suspend fun settle() {
        if (!leaving) return
        progress.snapTo(0f)
        leaving = false
    }
}

/** The preview the main navigation draws; a page inside a screen moves the same one. */
internal val LocalBackPreview = staticCompositionLocalOf { BackPreview() }

/**
 * [BackHandler] for the main navigation. In Expressive the open screen follows the back gesture through [preview]
 * and springs back when the gesture is let go early. [behind] says what shows behind it, as a state of the
 * [PulledContent] that draws [preview].
 */
@Composable
internal fun ScreenBackHandler(
    preview: BackPreview,
    enabled: Boolean,
    behind: () -> Any? = { null },
    onBack: () -> Unit,
) {
    val expressive = isExpressive()
    val motion = actuaMotion()
    val scope = rememberCoroutineScope()
    // Both stay registered: a handler added when the design is switched would come after those of the open screen.
    BackHandler(enabled = enabled && !expressive, onBack = onBack)
    PredictiveBackHandler(enabled = enabled && expressive) { events ->
        var begun = false
        var confirmed = false
        try {
            events.collect { event ->
                if (!begun) {
                    begun = true
                    preview.begin(behind())
                }
                preview.follow(event)
            }
            onBack()
            confirmed = true
        } finally {
            preview.end(confirmed, motion, preview.scope ?: scope)
        }
    }
}

/**
 * [ScreenBackHandler] for a page that fills its screen, such as one of Manage. Not for sheets and dialogs.
 * [leavesScreen] says that [onBack] closes the whole screen, so that the one it leads to can show behind it.
 */
@Composable
internal fun PageBackHandler(enabled: Boolean = true, leavesScreen: Boolean = false, onBack: () -> Unit) {
    val preview = LocalBackPreview.current
    ScreenBackHandler(preview, enabled, behind = { if (leavesScreen) preview.screenBehind() else null }, onBack = onBack)
}

/** Shrinks and rounds the open screen towards the edge opposite the back gesture. */
internal fun Modifier.backPreview(preview: BackPreview): Modifier = graphicsLayer {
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

/** Draws a [screen] of a [PulledContent] as the one pulled away by [preview], or as the one behind it. */
@Composable
internal fun Modifier.pulledScreen(preview: BackPreview, screen: AnimatedVisibilityScope): Modifier = when {
    !isExpressive() -> this
    !preview.showsBoth -> backPreview(preview)
    // Screens have no background of their own, and the one behind would show through.
    screen.transition.targetState == EnterExitState.PostExit ->
        backPreview(preview).background(MaterialTheme.colorScheme.background)
    else -> drawWithContent {
        drawContent()
        drawRect(Color.Black, alpha = 0.2f * preview.dim.value.coerceIn(0f, 1f))
    }
}
