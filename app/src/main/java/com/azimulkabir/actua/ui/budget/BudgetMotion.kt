package com.azimulkabir.actua.ui.budget

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/** The month the budget shows. Its amounts animate when they change within a month, not from one month to the next. */
internal val LocalBudgetMonth = compositionLocalOf { "" }

/**
 * Draws [amount] with [content]. In Expressive a changed amount rolls out as the new one rolls in, upwards for more and
 * downwards for less. An amount at rest is only its [content], so a long table costs nothing extra to scroll.
 */
@Composable
internal fun AmountChange(amount: Long, content: @Composable (Long) -> Unit) {
    if (!isExpressive()) {
        content(amount)
        return
    }
    val month = LocalBudgetMonth.current
    var settled by remember(month) { mutableLongStateOf(amount) }
    if (settled == amount) {
        content(amount)
        return
    }
    val motion = actuaMotion()
    val state = remember(month) { MutableTransitionState(settled) }
    state.targetState = amount
    rememberTransition(state, label = "budgetAmount").AnimatedContent(
        transitionSpec = { motion.amountChange(0, upwards = targetState > initialState) },
        contentAlignment = Alignment.CenterEnd,
    ) { shown -> content(shown) }
    LaunchedEffect(state.isIdle, amount) {
        if (state.isIdle && state.currentState == amount) settled = amount
    }
}

/** 0 at rest. In Expressive it rises to 1 and springs back when [amount] becomes overspent or stops being so. */
@Composable
internal fun zeroCrossing(amount: Long): Float {
    if (!isExpressive()) return 0f
    val month = LocalBudgetMonth.current
    val motion = actuaMotion()
    val overspent = amount < 0L
    val pulse = remember(month) { Animatable(0f) }
    var shown by remember(month) { mutableStateOf(overspent) }
    LaunchedEffect(month, overspent) {
        if (overspent == shown) return@LaunchedEffect
        shown = overspent
        pulse.animateTo(1f, motion.effects(0, MotionSpeed.Fast))
        pulse.animateTo(0f, motion.spatial(0))
    }
    return pulse.value.coerceAtLeast(0f)
}

private class MoneyFlight(val amount: Long, val from: Offset, val to: Offset)

/** Knows where the budget's rows are, so that money moved between two of them can be seen going there. */
@Stable
internal class MoneyFlights {
    private data class Place(val group: String?, val category: String?)

    private val places = mutableMapOf<Place, LayoutCoordinates>()
    private var overlay: LayoutCoordinates? = null
    private var flight by mutableStateOf<MoneyFlight?>(null)

    /** Sends [amount] on its way. Null names are To Budget. Does nothing unless both ends are on screen. */
    fun start(fromGroup: String?, fromCategory: String?, toGroup: String?, toCategory: String?, amount: Long) {
        val from = centerOf(Place(fromGroup, fromCategory)) ?: return
        val to = centerOf(Place(toGroup, toCategory)) ?: return
        flight = MoneyFlight(amount, from, to)
    }

    private fun centerOf(place: Place): Offset? {
        val area = overlay?.takeIf { it.isAttached } ?: return null
        val coordinates = places[place]?.takeIf { it.isAttached } ?: return null
        val bounds = area.localBoundingBoxOf(coordinates)
        if (bounds.isEmpty) return null
        // A category's balance is at the end of its row.
        return if (place.category == null) bounds.center else Offset(bounds.left + bounds.width * 0.85f, bounds.center.y)
    }

    /** Marks a row as where a category is, or To Budget for null names. */
    @Composable
    fun place(group: String?, category: String?): Modifier {
        val place = Place(group, category)
        DisposableEffect(place) { onDispose { places.remove(place) } }
        return Modifier.onPlaced { places[place] = it }
    }

    /** The amount on its way, over the budget it is placed in. */
    @Composable
    fun Overlay(hideDecimalPlaces: Boolean, scope: BoxScope) {
        Box(with(scope) { Modifier.matchParentSize().zIndex(2f).onPlaced { overlay = it } }) {
            val current = flight ?: return@Box
            val progress = remember(current) { Animatable(0f) }
            val motion = actuaMotion()
            LaunchedEffect(current) {
                delay(SHEET_CLOSING_MILLIS)
                progress.animateTo(1f, motion.spatial(0, MotionSpeed.Slow))
                flight = null
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shadowElevation = 6.dp,
                // The amounts in the two rows already say what moved.
                modifier = Modifier.clearAndSetSemantics {}.graphicsLayer {
                    val done = progress.value
                    val at = lerp(current.from, current.to, done)
                    translationX = at.x - size.width / 2
                    translationY = at.y - size.height / 2
                    val visible = sin(done.coerceIn(0f, 1f) * PI).toFloat()
                    alpha = (visible * 3f).coerceAtMost(1f)
                    scaleX = 0.8f + 0.3f * visible
                    scaleY = scaleX
                },
            ) {
                Text(
                    formatMoneyCents(current.amount, hideDecimalPlaces),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                )
            }
        }
    }

    private companion object {
        /** The sheet the money was moved in closes first. */
        const val SHEET_CLOSING_MILLIS = 150L
    }
}

/** Null in Classic, where the amounts just change. */
@Composable
internal fun rememberMoneyFlights(): MoneyFlights? {
    val flights = remember { MoneyFlights() }
    return flights.takeIf { isExpressive() }
}
