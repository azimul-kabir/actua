package com.azimulkabir.actua.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive

/*
 * Material's chips, imported under their usual names like the buttons in ActuaButtons.kt. In Classic each one is
 * exactly Material's chip. In Expressive chips are filled and a little taller than Material's default, so that a chosen
 * filter visibly turns fully round, in the colors of ActuaChoiceGroup. Every chip changes shape when pressed.
 */

/** Material's 32 dp leaves its 12 dp corners looking almost fully round, chosen or not. */
private val ExpressiveChipHeight = 40.dp

/**
 * In Expressive a check mark grows in when it is selected, unless the chip already carries an icon.
 * [classicColors] applies to Classic only.
 */
@Composable
fun ActuaFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    classicColors: SelectableChipColors? = null,
) {
    if (isExpressive()) {
        FilterChip(
            selected = selected,
            onClick = onClick,
            label = {
                if (leadingIcon != null || trailingIcon != null) {
                    label()
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SelectedCheck(selected)
                        label()
                    }
                }
            },
            shapes = FilterChipDefaults.shapes(),
            modifier = modifier.heightIn(min = ExpressiveChipHeight),
            enabled = enabled,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            colors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimary,
            ),
            border = null,
        )
    } else {
        FilterChip(
            selected = selected,
            onClick = onClick,
            label = label,
            modifier = modifier,
            enabled = enabled,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            colors = classicColors ?: FilterChipDefaults.filterChipColors(),
        )
    }
}

@Composable
fun ActuaAssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    if (isExpressive()) {
        val interactionSource = remember { MutableInteractionSource() }
        AssistChip(
            onClick, label, modifier.heightIn(min = ExpressiveChipHeight), enabled, leadingIcon, trailingIcon,
            shape = expressiveChipShape(interactionSource),
            colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            border = null,
            interactionSource = interactionSource,
        )
    } else {
        AssistChip(onClick, label, modifier, enabled, leadingIcon, trailingIcon)
    }
}

@Composable
fun ActuaSuggestionChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: @Composable (() -> Unit)? = null,
) {
    if (isExpressive()) {
        val interactionSource = remember { MutableInteractionSource() }
        SuggestionChip(
            onClick, label, modifier.heightIn(min = ExpressiveChipHeight), enabled, icon,
            shape = expressiveChipShape(interactionSource),
            colors = SuggestionChipDefaults.suggestionChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            border = null,
            interactionSource = interactionSource,
        )
    } else {
        SuggestionChip(onClick, label, modifier, enabled, icon)
    }
}

/** Lets a chip in a lazy row spring to its new place as others come and go. Classic chips just move. */
@Composable
fun LazyItemScope.chipPlacement(): Modifier {
    if (!isExpressive()) return Modifier
    val motion = actuaMotion()
    return Modifier.animateItem(
        fadeInSpec = motion.effects(0),
        placementSpec = motion.spatial(0),
        fadeOutSpec = motion.effects(0),
    )
}

/** The corners Material gives an unselected filter chip, which tighten while pressed as the filter chip's do. */
@Composable
private fun expressiveChipShape(interactionSource: InteractionSource): Shape {
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        if (pressed) 8.dp else 12.dp,
        actuaMotion().spatial(0, MotionSpeed.Fast),
        label = "chipCorner",
    )
    return RoundedCornerShape(corner.coerceAtLeast(0.dp))
}
