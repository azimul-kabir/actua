package com.azimulkabir.actua.ui.categories

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.PinnableContainer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.azimulkabir.actua.ui.components.rememberActuaHaptics

internal val CategoryOrderRowHeight = 56.dp

/** A drag swaps adjacent equal-height rows in memory. Only the active row reads the drag offset. */
internal class CategoryOrderDrag(private val list: LazyListState) {
    var key by mutableStateOf<String?>(null)
        private set
    private var offset by mutableFloatStateOf(0f)
    private var rowHeight = 0
    private var pointerTop = 0f
    private var blockedDirection = 0
    private var pinnedItem: PinnableContainer.PinnedHandle? = null

    fun start(key: String, itemContainer: PinnableContainer?): Boolean {
        if (this.key != null) return false
        val item = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return false
        rowHeight = item.size
        pointerTop = item.offset.toFloat()
        // The pointer remains on this item's handle while its layout slot scrolls past an edge.
        pinnedItem = itemContainer?.pin()
        offset = 0f
        blockedDirection = 0
        this.key = key
        return true
    }

    fun end(key: String): Boolean {
        if (this.key != key) return false
        cancel()
        return true
    }

    fun cancel() {
        key = null
        val pinned = pinnedItem
        pinnedItem = null
        pinned?.release()
    }

    fun move(key: String, delta: Float, fromScroll: Boolean, step: (Int) -> Boolean, tick: () -> Unit) {
        if (this.key != key) return
        if (!fromScroll) pointerTop += delta
        offset += delta
        val direction = if (offset > 0) 1 else -1
        var stepped = false
        while (offset * direction > rowHeight / 2f) {
            if (!step(direction)) {
                blockedDirection = direction
                offset = direction * rowHeight / 2f
                break
            }
            stepped = true
            blockedDirection = 0
            offset -= direction * rowHeight
            tick()
        }
        if (stepped) {
            // Normally LazyColumn anchors by key. Here the indices must stay in place as keys swap.
            list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        }
    }

    fun edgeFraction(zone: Float): Float {
        val layout = list.layoutInfo
        val top = pointerTop
        val bottom = top + rowHeight
        // The main list uses bottom content padding to clear the overlaid tab bar.
        val end = (layout.viewportEndOffset - layout.afterContentPadding).toFloat().coerceAtLeast(zone * 2)
        return when {
            top < zone && blockedDirection != -1 -> -((zone - top) / zone).coerceAtMost(1f)
            bottom > end - zone && blockedDirection != 1 -> ((bottom - end + zone) / zone).coerceAtMost(1f)
            else -> 0f
        }
    }

    fun LazyItemScope.itemModifier(key: String): Modifier =
        if (this@CategoryOrderDrag.key == key) {
            Modifier.zIndex(1f).graphicsLayer { translationY = offset }
        } else Modifier.animateItem()
}

@Composable
internal fun rememberCategoryOrderDrag(
    list: LazyListState,
    onStep: (key: String, direction: Int) -> Boolean,
): Pair<CategoryOrderDrag, (String, Float) -> Unit> {
    val drag = remember(list) { CategoryOrderDrag(list) }
    val haptics = rememberActuaHaptics()
    DisposableEffect(drag) { onDispose(drag::cancel) }
    val move: (String, Float, Boolean) -> Unit = { key, delta, fromScroll ->
        drag.move(key, delta, fromScroll, { onStep(key, it) }, haptics::reorder)
    }
    val activeKey = drag.key
    val density = LocalDensity.current
    val edge = with(density) { 64.dp.toPx() }
    val speed = with(density) { 900.dp.toPx() }
    val currentMove = rememberUpdatedState(move)
    LaunchedEffect(activeKey, edge, speed) {
        if (activeKey == null) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (drag.key == activeKey) {
            val frame = withFrameNanos { it }
            val elapsed = ((frame - previous) / 1_000_000_000f).coerceAtMost(0.04f)
            previous = frame
            val delta = drag.edgeFraction(edge) * speed * elapsed
            if (delta != 0f) {
                val scrolled = list.scrollBy(delta)
                currentMove.value(activeKey, scrolled, true)
            }
        }
    }
    return drag to { key, delta -> move(key, delta, false) }
}
