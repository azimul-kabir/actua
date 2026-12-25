package com.azimulkabir.actua.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.DecorativeShape
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion

/**
 * The large [icon] on a decorative shape that heads the Expressive welcome and lock screens. It springs in once,
 * and its shape closes to a circle while [round].
 */
@Composable
internal fun WelcomeBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 144.dp,
    round: Boolean = false,
    /** False when it takes the place of one that is already on screen. */
    arrives: Boolean = true,
) {
    val motion = actuaMotion()
    val arrival = remember { Animatable(if (arrives) 0.6f else 1f) }
    LaunchedEffect(Unit) { arrival.animateTo(1f, motion.spatial(0, MotionSpeed.Slow)) }
    val roundness = animateFloatAsState(if (round) 1f else 0f, motion.spatial(0), label = "badgeShape")
    val shape = DecorativeShape.Welcome.morphToCircle(remember(roundness) { { roundness.value } })
    Box(
        modifier
            .graphicsLayer {
                scaleX = arrival.value
                scaleY = arrival.value
            }
            .size(size)
            .background(MaterialTheme.colorScheme.primaryContainer, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(size / 3),
        )
    }
}
