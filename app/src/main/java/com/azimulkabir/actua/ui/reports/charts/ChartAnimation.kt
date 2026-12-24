package com.azimulkabir.actua.ui.reports.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import com.azimulkabir.actua.ui.theme.systemAnimationsEnabled

/** Entrance animation length for lines, bars and slices. */
const val CHART_REVEAL_MILLIS = 450

/**
 * Progress from 0 to 1 for a chart's entrance animation, replayed when [key] changes (new data or a
 * new range, not a selection). Read `.value` inside a draw block so frames don't recompose. When the
 * system animator duration scale is 0 it starts at 1, so nothing animates.
 */
@Composable
fun rememberChartReveal(key: Any?): Animatable<Float, AnimationVector1D> {
    val context = LocalContext.current
    val enabled = remember(context) { systemAnimationsEnabled(context) }
    val motion = actuaMotion()
    val progress = remember(key) { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(progress) {
        if (enabled) progress.animateTo(1f, motion.progress(CHART_REVEAL_MILLIS))
    }
    return progress
}

/**
 * The numbers a chart draws, on their way from what it drew before to new ones. Each number is a fraction of the
 * chart (or an angle), by series and then by position. Read them inside a draw block so frames don't recompose.
 */
class ChartMorph internal constructor(
    private val from: List<List<Float>>,
    private val to: List<List<Float>>,
    internal val progress: Animatable<Float, AnimationVector1D>,
) {
    val isMoving: Boolean get() = progress.value < 1f

    operator fun get(series: Int, position: Int): Float {
        val target = to[series][position]
        val start = from[series][position]
        return start + (target - start) * progress.value
    }

    internal fun current(): List<List<Float>> = to.indices.map { s -> to[s].indices.map { this[s, it] } }
}

/**
 * Moves a chart from the numbers it showed to [values] whenever they change, in Expressive only; null in Classic,
 * which plays [rememberChartReveal] again instead. When the number of positions changes, the old shape is stretched
 * over the new ones, or with [absent] a new position starts from its series' value there. [growFrom] is where
 * everything starts the first time; null shows the first values as they are.
 */
@Composable
fun rememberChartMorph(values: List<List<Float>>, growFrom: Float? = null, absent: List<Float>? = null): ChartMorph? {
    if (!isExpressive()) return null
    val context = LocalContext.current
    val enabled = remember(context) { systemAnimationsEnabled(context) }
    val spec = actuaMotion().progress<Float>(CHART_REVEAL_MILLIS)
    val last = remember { arrayOfNulls<ChartMorph>(1) }
    val morph = remember(values) {
        val shown = last[0]?.current()
        val from = values.mapIndexed { s, series ->
            val old = shown?.getOrNull(s)
            when {
                old != null -> fitSeries(old, series.size, absent?.get(s))
                growFrom != null -> series.map { growFrom }
                else -> series
            }
        }
        ChartMorph(from, values, Animatable(if (enabled && from != values) 0f else 1f)).also { last[0] = it }
    }
    LaunchedEffect(morph) { if (morph.isMoving) morph.progress.animateTo(1f, spec) }
    return morph
}

/** [old] laid over [size] positions: filled up with [absent], or stretched to fit when that is null. */
internal fun fitSeries(old: List<Float>, size: Int, absent: Float?): List<Float> = when {
    old.size == size -> old
    absent != null -> List(size) { old.getOrElse(it) { absent } }
    old.isEmpty() -> List(size) { 0f }
    else -> List(size) { i ->
        val at = if (size == 1) old.lastIndex.toFloat() else i * old.lastIndex.toFloat() / (size - 1)
        val before = at.toInt().coerceIn(0, old.lastIndex)
        val after = (before + 1).coerceAtMost(old.lastIndex)
        old[before] + (old[after] - old[before]) * (at - before)
    }
}
