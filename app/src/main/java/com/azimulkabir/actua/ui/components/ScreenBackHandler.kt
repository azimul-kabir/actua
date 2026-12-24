package com.azimulkabir.actua.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * How far a back gesture has pulled the open screen away. [scope] outlives the screens, so that the spring back
 * doesn't stop halfway when the screen that took the gesture has gone.
 */
@Stable
internal class BackPreview(val scope: CoroutineScope? = null) {
    val progress = Animatable(0f)
    var fromLeftEdge by mutableStateOf(true)
}

/** The preview the main navigation draws; a page inside a screen moves the same one. */
internal val LocalBackPreview = staticCompositionLocalOf { BackPreview() }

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
            (preview.scope ?: scope).launch { preview.progress.animateTo(0f, motion.spatial(0)) }
        }
    }
}

/** [ScreenBackHandler] for a page that fills its screen, such as one of Manage. Not for sheets and dialogs. */
@Composable
internal fun PageBackHandler(enabled: Boolean = true, onBack: () -> Unit) =
    ScreenBackHandler(LocalBackPreview.current, enabled, onBack)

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
