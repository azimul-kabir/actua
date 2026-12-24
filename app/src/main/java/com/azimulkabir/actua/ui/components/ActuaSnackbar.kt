package com.azimulkabir.actua.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive

/** Test tag on every snackbar the app shows, so tests can find the container itself. */
const val ActuaSnackbarTag = "actuaSnackbar"

/**
 * The app's snackbar host. It replaces Material's default near-black (inverse surface) snackbar
 * with the same tonal surface, corner radius and accent colour as the app's cards and sheets, so
 * messages such as "No network" or "Merged transactions" read as part of Actua rather than as a
 * system or developer message. In Expressive it is rounder, springs up from below and can be swiped away.
 */
@Composable
fun ActuaSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState, modifier) { data ->
        if (isExpressive()) key(data) { SwipeableSnackbar(data) } else ActuaSnackbar(data)
    }
}

@Composable
private fun SwipeableSnackbar(data: SnackbarData) {
    val threshold = SwipeToDismissBoxDefaults.positionalThreshold
    val swipe = remember { SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, threshold) }
    val motion = actuaMotion()
    val rise = remember { Animatable(1f) }
    LaunchedEffect(Unit) { rise.animateTo(0f, motion.spatial(0, MotionSpeed.Fast)) }
    SwipeToDismissBox(
        state = swipe,
        backgroundContent = {},
        modifier = Modifier.graphicsLayer { translationY = rise.value * size.height },
        onDismiss = { data.dismiss() },
    ) { ActuaSnackbar(data, Modifier.weight(1f)) }
}

@Composable
fun ActuaSnackbar(data: SnackbarData, modifier: Modifier = Modifier) {
    val expressive = isExpressive()
    val shape = if (expressive) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large
    Snackbar(
        snackbarData = data,
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .then(if (expressive) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape))
            .testTag(ActuaSnackbarTag),
        shape = shape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        actionColor = MaterialTheme.colorScheme.primary,
        actionContentColor = MaterialTheme.colorScheme.primary,
        dismissActionContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
