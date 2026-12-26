package com.azimulkabir.actua.ui.components

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.translate
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The side a swiped row moves away from, which is where its action shows. */
internal enum class SwipeSide { Start, End }

/**
 * A row that runs [onSwipe] when it is swiped far enough; it always returns to its place afterwards. In Expressive
 * the row is magnetic: it holds back at first, snaps free to the finger past [SwipeDetachDistance], sticks again
 * when moved back, and springs home when let go. Classic keeps Material's swipe-to-dismiss.
 *
 * [reveal] draws what the row uncovers on a side; `armed` is true while letting go would run the action.
 */
@Composable
internal fun SwipeActionBox(
    startEnabled: Boolean,
    endEnabled: Boolean,
    onSwipe: (SwipeSide) -> Unit,
    reveal: @Composable (side: SwipeSide, armed: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    /** Margins the content draws itself, left and right of the card that visibly moves, and above it. */
    cardInset: Dp = 0.dp,
    cardTopInset: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    if (isExpressive()) {
        MagneticSwipeBox(startEnabled, endEnabled, onSwipe, reveal, modifier, cardInset, cardTopInset, content)
    } else {
        DismissSwipeBox(startEnabled, endEnabled, onSwipe, reveal, modifier, content)
    }
}

@Composable
private fun MagneticSwipeBox(
    startEnabled: Boolean,
    endEnabled: Boolean,
    onSwipe: (SwipeSide) -> Unit,
    reveal: @Composable (SwipeSide, Boolean) -> Unit,
    modifier: Modifier,
    cardInset: Dp,
    cardTopInset: Dp,
    content: @Composable () -> Unit,
) {
    val state = remember { MagneticSwipeState() }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val detachDistance = with(density) { SwipeDetachDistance.toPx() }
    val flingBack = with(density) { SwipeFlingBackVelocity.toPx() }
    val snap = actuaMotion().spatial<Float>(0, MotionSpeed.Fast)
    val settle = actuaMotion().spatial<Float>(0)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var width by remember { mutableFloatStateOf(0f) }
    val side by remember { derivedStateOf { state.side } }
    // The moving row rounds off once it is free, so it reads as lifted out of its group.
    val corner by animateDpAsState(
        if (state.detached) ExpressiveGroupOuterCorner else 0.dp, actuaMotion().spatial(0, MotionSpeed.Fast), label = "swipeCorner",
    )
    Box(
        modifier
            .onSizeChanged { width = it.width.toFloat() }
            .draggable(
                state = rememberDraggableState { delta ->
                    val min = if (endEnabled) -width else 0f
                    val max = if (startEnabled) width else 0f
                    state.drag(delta, min, max, detachDistance, scope, snap)
                },
                orientation = Orientation.Horizontal,
                reverseDirection = rtl,
                onDragStopped = { velocity -> state.release(velocity, flingBack, scope, settle)?.let(onSwipe) },
            ),
        propagateMinConstraints = true,
    ) {
        side?.let { shown -> Box(Modifier.matchParentSize()) { reveal(shown, state.detached) } }
        Box(
            Modifier.graphicsLayer {
                translationX = if (rtl) -state.offset else state.offset
                val radius = corner.coerceAtLeast(0.dp)
                clip = radius > 0.dp
                if (clip) shape = InsetShape(RoundedCornerShape(radius), cardInset, cardTopInset)
            },
            propagateMinConstraints = true,
        ) { content() }
    }
}

/**
 * Where a magnetic row is. [pulled] is how far the finger has gone; the row itself is at [offset]. Positive is
 * towards the end of the line, which uncovers the start side.
 */
@Stable
internal class MagneticSwipeState {
    private var pulled by mutableFloatStateOf(0f)

    /** What is left to catch up after the row changed between held and free, or was let go; animates to 0. */
    private var lag by mutableFloatStateOf(0f)
    private var catchUp: Job? = null

    /** Which way the row was pulled when it was let go, so a spring swinging past home doesn't flash the other side. */
    private var releasedTowards by mutableFloatStateOf(0f)

    /** Whether the row is free of its place, so that letting go runs its action. */
    var detached by mutableStateOf(false)
        private set

    val offset: Float get() = magneticOffset(pulled, detached) + lag

    /** The side the row uncovers. Null at rest and while it swings past its place. */
    val side: SwipeSide? get() = when {
        pulled == 0f && sign(offset) != releasedTowards -> null
        offset > 0f -> SwipeSide.Start
        offset < 0f -> SwipeSide.End
        else -> null
    }

    /** Moves the finger by [delta], keeping it from [min] to [max]. */
    fun drag(delta: Float, min: Float, max: Float, detachDistance: Float, scope: CoroutineScope, spec: FiniteAnimationSpec<Float>) {
        val before = offset
        pulled = (pulled + delta).coerceIn(min, max)
        val free = isSwipeDetached(pulled, detached, detachDistance)
        if (free != detached) {
            detached = free
            // The row stays where it was drawn and springs to the finger, or back under the magnet's hold.
            catchUpFrom(before - magneticOffset(pulled, free), scope, spec)
        }
    }

    /**
     * Lets go and springs the row home. Returns the side whose action to run, or null when the row was still held
     * or is flung back faster than [flingBack].
     */
    fun release(velocity: Float, flingBack: Float, scope: CoroutineScope, spec: FiniteAnimationSpec<Float>): SwipeSide? {
        val run = side.takeIf { detached && velocity * sign(pulled) > -flingBack }
        val from = offset
        releasedTowards = sign(from)
        pulled = 0f
        detached = false
        catchUpFrom(from, scope, spec)
        return run
    }

    private fun catchUpFrom(distance: Float, scope: CoroutineScope, spec: FiniteAnimationSpec<Float>) {
        catchUp?.cancel()
        // Set here, not in the coroutine, so the row never jumps for the frame before it starts.
        lag = distance
        catchUp = scope.launch { animate(distance, 0f, animationSpec = spec) { value, _ -> lag = value } }
    }
}

/** How far the row moves for a finger [pulled] this far: with it when [detached], and only part of the way when held. */
internal fun magneticOffset(pulled: Float, detached: Boolean): Float = if (detached) pulled else pulled * HELD_FOLLOW

/** Whether the row is free. It sticks again a little closer in than it came loose, so it doesn't flicker between the two. */
internal fun isSwipeDetached(pulled: Float, wasDetached: Boolean, detachDistance: Float): Boolean =
    abs(pulled) >= if (wasDetached) detachDistance * REATTACH_FRACTION else detachDistance

/** How far the finger pulls a row before it comes loose. */
private val SwipeDetachDistance = 72.dp

/** Per second; letting go of a free row while flinging it back this fast cancels the swipe. */
private val SwipeFlingBackVelocity = 125.dp
private const val HELD_FOLLOW = 0.45f
private const val REATTACH_FRACTION = 0.7f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DismissSwipeBox(
    startEnabled: Boolean,
    endEnabled: Boolean,
    onSwipe: (SwipeSide) -> Unit,
    reveal: @Composable (SwipeSide, Boolean) -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val currentOnSwipe by rememberUpdatedState(onSwipe)
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            value.side()?.let(currentOnSwipe)
            false
        },
    )
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = startEnabled,
        enableDismissFromEndToStart = endEnabled,
        backgroundContent = { state.dismissDirection.side()?.let { reveal(it, false) } },
    ) { content() }
}

@OptIn(ExperimentalMaterial3Api::class)
private fun SwipeToDismissBoxValue.side(): SwipeSide? = when (this) {
    SwipeToDismissBoxValue.StartToEnd -> SwipeSide.Start
    SwipeToDismissBoxValue.EndToStart -> SwipeSide.End
    SwipeToDismissBoxValue.Settled -> null
}

/** [shape] drawn [inset] in from the left and right edges and [topInset] down from the top. */
internal class InsetShape(private val shape: Shape, private val inset: Dp, private val topInset: Dp = 0.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val side = with(density) { inset.toPx() }
        val top = with(density) { topInset.toPx() }
        val inner = Size((size.width - 2 * side).coerceAtLeast(0f), (size.height - top).coerceAtLeast(0f))
        val offset = Offset(side, top)
        return when (val outline = shape.createOutline(inner, layoutDirection, density)) {
            is Outline.Rectangle -> Outline.Rectangle(outline.rect.translate(offset))
            is Outline.Rounded -> Outline.Rounded(outline.roundRect.translate(offset))
            is Outline.Generic -> Outline.Generic(Path().apply { addPath(outline.path, offset) })
        }
    }
}
