package com.azimulkabir.actua.ui.reports.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.azimulkabir.actua.ui.theme.actuaMotion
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
