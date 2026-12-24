package com.azimulkabir.actua.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion

/** A stretch of a card from [top] to [bottom], in pixels from the card's top edge. */
internal data class CardSpan(val top: Float, val bottom: Float)

/** The rows left in a card [height] tall once its [gaps] are taken out, top to bottom. Empty rows are dropped. */
internal fun cardRows(height: Float, gaps: Collection<CardSpan>): List<CardSpan> {
    val rows = mutableListOf<CardSpan>()
    var top = 0f
    gaps.sortedBy { it.top }.forEach { gap ->
        if (gap.top > top) rows += CardSpan(top, gap.top.coerceAtMost(height))
        top = maxOf(top, gap.bottom)
    }
    if (height > top) rows += CardSpan(top, height)
    return rows
}

/** Where the gaps between the rows of one [ExpressiveCard] are, and which row is pressed. */
internal class CardGaps {
    var card: LayoutCoordinates? = null
    val spans = mutableStateMapOf<Any, CardSpan>()

    fun place(key: Any, gap: LayoutCoordinates) {
        val card = card?.takeIf { it.isAttached && gap.isAttached } ?: return
        // A divider in a dialog or menu opened from the card isn't part of it.
        if (card.findRootCoordinates() != gap.findRootCoordinates()) return
        // Rows that are opening or closing clip what they don't show yet, dividers included.
        val shown = card.localBoundingBoxOf(gap, clipBounds = true)
        val span = CardSpan(shown.top, shown.bottom)
        if (shown.height <= 0f) spans.remove(key) else if (spans[key] != span) spans[key] = span
    }
}

/** The Expressive card around the current content; null outside one, where dividers are drawn as lines. */
internal val LocalCardGaps = staticCompositionLocalOf<CardGaps?> { null }

/**
 * A card whose rows each stand on their own surface: large corners at the outside of the card, small ones between
 * rows, and a pressed row rounded all the way round. An [ActuaCardDivider] inside it marks where one row ends and
 * the next starts, so the same content draws a divided card in Classic.
 */
@Composable
internal fun ExpressiveCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val gaps = remember { CardGaps() }
    val color = MaterialTheme.colorScheme.surfaceContainer
    var pressed by remember { mutableStateOf(false) }
    var pressedY by remember { mutableFloatStateOf(0f) }
    val press by animateFloatAsState(
        if (pressed) 1f else 0f, actuaMotion().spatial(0, MotionSpeed.Fast), label = "cardRowPress",
    )
    val path = remember { Path() }
    Surface(
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .fillMaxWidth()
            .onPlaced { gaps.card = it }
            .onRowPress { position ->
                pressed = position != null
                position?.let { pressedY = it.y }
            }
            .drawWithContent {
                val outer = ExpressiveGroupOuterCorner.toPx()
                val inner = ExpressiveGroupInnerCorner.toPx()
                val rows = cardRows(size.height, gaps.spans.values)
                path.rewind()
                rows.forEachIndexed { index, row ->
                    val between = if (pressedY in row.top..row.bottom) {
                        (inner + (outer - inner) * press).coerceAtLeast(0f)
                    } else inner
                    val top = CornerRadius(if (index == 0) outer else between)
                    val bottom = CornerRadius(if (index == rows.lastIndex) outer else between)
                    path.addRoundRect(RoundRect(0f, row.top, size.width, row.bottom, top, top, bottom, bottom))
                }
                drawPath(path, color)
                clipPath(path) { this@drawWithContent.drawContent() }
            },
    ) {
        CompositionLocalProvider(LocalCardGaps provides gaps) { Column(content = content) }
    }
}

/** The gap an [ActuaCardDivider] leaves in an [ExpressiveCard]. */
@Composable
internal fun CardGap(gaps: CardGaps, modifier: Modifier = Modifier) {
    val key = remember { Any() }
    DisposableEffect(gaps, key) { onDispose { gaps.spans.remove(key) } }
    Spacer(modifier.fillMaxWidth().height(ExpressiveGroupGap).onGloballyPositioned { gaps.place(key, it) })
}

/**
 * Calls [onPress] with the position of a finger that lands on something tappable inside, and with null when it
 * lifts or starts to scroll. It only watches, so taps and scrolling work as before.
 */
internal fun Modifier.onRowPress(onPress: (Offset?) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
        if (!down.isConsumed) return@awaitEachGesture
        onPress(down.position)
        try {
            do {
                val event = awaitPointerEvent(PointerEventPass.Final)
            } while (event.changes.any { it.pressed } && event.changes.none { it.isConsumed })
        } finally {
            onPress(null)
        }
    }
}
