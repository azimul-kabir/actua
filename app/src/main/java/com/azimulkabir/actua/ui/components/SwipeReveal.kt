package com.azimulkabir.actua.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive

/**
 * What a swiped row uncovers: [icon], with an optional [label], at the side the row moves away from. In Expressive
 * the icon grows, with a haptic tick, once letting go would run the action.
 */
@Composable
internal fun RowScope.SwipeReveal(
    state: SwipeToDismissBoxState,
    icon: ImageVector,
    label: String?,
    containerColor: Color,
    contentColor: Color,
    inset: Dp = 0.dp,
) {
    val fromStart = state.dismissDirection == SwipeToDismissBoxValue.StartToEnd
    val expressive = isExpressive()
    val armed = expressive && state.targetValue != SwipeToDismissBoxValue.Settled
    val haptics = rememberActuaHaptics()
    LaunchedEffect(armed) { if (armed) haptics.swipeArmed() }
    val scale by animateFloatAsState(
        if (armed) ARMED_ICON_SCALE else 1f, actuaMotion().spatial(0, MotionSpeed.Fast), label = "swipeIcon",
    )
    Row(
        Modifier.fillMaxSize().background(containerColor).padding(horizontal = inset + 20.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm, if (fromStart) Alignment.Start else Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val glyph = @Composable {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            })
        }
        if (fromStart) glyph()
        label?.let { Text(it, color = contentColor, style = MaterialTheme.typography.labelLarge) }
        if (!fromStart) glyph()
    }
}

private const val ARMED_ICON_SCALE = 1.3f
