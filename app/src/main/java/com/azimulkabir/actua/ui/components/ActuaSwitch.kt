package com.azimulkabir.actua.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive

/**
 * Material's switch, imported as `Switch`. In Expressive a check mark springs into the thumb when it is turned on;
 * it shows at once on a switch that is already on. In Classic it is exactly Material's switch.
 */
@Composable
fun ActuaSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (!isExpressive()) {
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled)
        return
    }
    var turnedOff by remember { mutableStateOf(!checked) }
    LaunchedEffect(checked) { if (!checked) turnedOff = true }
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        thumbContent = if (checked) {
            { ThumbCheck(grows = turnedOff) }
        } else null,
    )
}

@Composable
private fun ThumbCheck(grows: Boolean) {
    var shown by remember { mutableStateOf(!grows) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(
        if (shown) 1f else 0f, actuaMotion().spatial(0, MotionSpeed.Fast), label = "switchCheck",
    )
    Icon(
        Icons.Filled.Check,
        contentDescription = null,
        modifier = Modifier.size(SwitchDefaults.IconSize).graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    )
}
