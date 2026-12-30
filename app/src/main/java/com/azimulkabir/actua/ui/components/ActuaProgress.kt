package com.azimulkabir.actua.ui.components

import kotlinx.coroutines.delay
import com.azimulkabir.actua.ui.theme.DecorativeShape
import androidx.compose.ui.draw.scale
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.actuaPillShape
import com.azimulkabir.actua.ui.theme.isExpressive
import com.azimulkabir.actua.ui.theme.systemAnimationsEnabled

/*
 * Waiting and progress. Material's loading indicator is still experimental, so it is only used in this file.
 */

/** A wait of unknown length: Material's spinner in Classic, the shape-changing loading indicator in Expressive. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ActuaLoading(
    modifier: Modifier = Modifier,
    strokeWidth: Dp = ProgressIndicatorDefaults.CircularStrokeWidth,
) {
    when {
        !isExpressive() -> CircularProgressIndicator(modifier, strokeWidth = strokeWidth)
        rememberAnimationsEnabled() -> LoadingIndicator(modifier)
        // The indicator would still jump from shape to shape, so hold one shape and keep announcing a wait.
        else -> Box(
            modifier
                .progressSemantics()
                .size(LoadingIndicatorDefaults.ContainerWidth, LoadingIndicatorDefaults.ContainerHeight),
        ) {
            LoadingIndicator(progress = { 1f }, modifier = Modifier.fillMaxSize().clearAndSetSemantics {})
        }
    }
}

/**
 * [content] for [value], or [loading] while it is null. In Expressive one fades into the other; a new value that
 * replaces another is shown at once. Draw only what [content] is given: it may still be fading out after [value] is
 * gone. It should have a single root, because the two are laid over each other.
 */
@Composable
fun <T : Any> ActuaLoadingFade(
    value: T?,
    modifier: Modifier = Modifier,
    loading: @Composable () -> Unit,
    content: @Composable (T) -> Unit,
) {
    if (!isExpressive()) {
        if (value == null) loading() else content(value)
        return
    }
    val motion = actuaMotion()
    AnimatedContent(
        targetState = value,
        modifier = modifier,
        contentKey = { it == null },
        transitionSpec = {
            fadeIn(motion.effects(0)) togetherWith fadeOut(motion.effects(0, MotionSpeed.Fast)) using
                SizeTransform(clip = false) { _, _ -> motion.effects(0) }
        },
        label = "loadingFade",
    ) { shown -> if (shown == null) loading() else content(shown) }
}

/**
 * The state of a piece of work, for the start of its button or row: [ActuaLoading] while [busy]. In Expressive a check
 * mark then springs in for a moment, once for each increase of [completions], so count only the runs that succeeded.
 */
@Composable
fun ActuaWorkMark(
    busy: Boolean,
    completions: Int,
    modifier: Modifier = Modifier,
    size: Dp? = null,
    strokeWidth: Dp = ProgressIndicatorDefaults.CircularStrokeWidth,
) {
    if (busy) {
        ActuaLoading(if (size != null) modifier.size(size) else modifier, strokeWidth)
        return
    }
    if (!isExpressive()) return
    var shown by remember { mutableIntStateOf(completions) }
    if (completions <= shown) return
    ActuaDoneMark(modifier, size ?: 24.dp)
    LaunchedEffect(completions) {
        delay(DONE_MARK_MILLIS)
        shown = completions
    }
}

/** A check mark on a round badge that springs in, for work that has just finished. The words beside it say what did. */
@Composable
fun ActuaDoneMark(modifier: Modifier = Modifier, size: Dp = 24.dp) {
    val scale = remember { Animatable(0f) }
    val spec = actuaMotion().spatial<Float>(0)
    LaunchedEffect(Unit) { scale.animateTo(1f, spec) }
    Box(
        modifier.size(size).scale(scale.value).background(MaterialTheme.colorScheme.primary, DecorativeShape.Cleared.toShape()),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(size * 0.65f),
        )
    }
}

private const val DONE_MARK_MILLIS = 1_600L

/** A longer piece of work of unknown length, across the width it is given. */
@Composable
fun ActuaLinearLoading(modifier: Modifier = Modifier) {
    if (isExpressive()) LinearWavyProgressIndicator(modifier) else LinearProgressIndicator(modifier)
}

/** How far along a single goal is, such as a loan being paid off. Use [ActuaProgressBar] where many are listed. */
@Composable
fun ActuaProgress(progress: Float, modifier: Modifier = Modifier) {
    if (!isExpressive()) {
        LinearProgressIndicator(progress = { progress }, modifier = modifier)
        return
    }
    val shown by animateFloatAsState(progress, actuaMotion().progress(0), label = "progress")
    LinearWavyProgressIndicator(
        progress = { shown },
        modifier = modifier,
        waveSpeed = if (rememberAnimationsEnabled()) WavyProgressIndicatorDefaults.LinearDeterminateWavelength else 0.dp,
    )
}

/** A flat bar for lists of categories, where waves on every row would be too busy. In Expressive it glides to a new value. */
@Composable
fun ActuaProgressBar(progress: Float, color: Color, trackColor: Color, modifier: Modifier = Modifier) {
    val expressive = isExpressive()
    val animated by animateFloatAsState(progress, actuaMotion().progress(0), label = "progressBar")
    LinearProgressIndicator(
        progress = { if (expressive) animated else progress },
        modifier = modifier.clip(actuaPillShape()),
        color = color,
        trackColor = trackColor,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

/** Pull to refresh with the haptic tap. In Expressive the indicator changes shape as it is pulled. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ActuaPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val haptics = rememberActuaHaptics()
    val state = rememberPullToRefreshState()
    val expressive = isExpressive()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { haptics.refresh(); onRefresh() },
        modifier = modifier,
        state = state,
        indicator = {
            val top = Modifier.align(Alignment.TopCenter)
            if (expressive) {
                PullToRefreshDefaults.LoadingIndicator(state = state, isRefreshing = isRefreshing, modifier = top)
            } else {
                PullToRefreshDefaults.Indicator(state = state, isRefreshing = isRefreshing, modifier = top)
            }
        },
    ) {
        content()
    }
}

@Composable
private fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) { systemAnimationsEnabled(context) }
}
