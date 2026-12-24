package com.azimulkabir.actua.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedToggleButton
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive

/*
 * Material's chips, imported under their usual names like the buttons in ActuaButtons.kt. In Classic each one is
 * exactly Material's chip. Expressive follows Material's guidance for it
 * (https://m3.material.io/components/chips/guidelines):
 *
 * - Filter chips narrow down a list or a chart. They are outlined with 12 dp corners, and tonal and fully round when chosen.
 * - Filters on one page work alike: where several combine, a pick-one filter is a single ActuaMenuFilterChip.
 * - Choosing an option, a view or a sort order is an ActuaChoiceGroup, and one option to turn on or off an ActuaToggleChip.
 * - Assist and suggestion chips are extra small outlined buttons.
 */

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
            modifier = modifier,
            enabled = enabled,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            colors = FilterChipDefaults.tonalFilterChipColors(),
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

/**
 * A filter that takes one of [options] (value to label), picked from a menu. It shows [label] and is not selected while
 * [selected] is [default], and names the picked option otherwise. For Expressive filter rows whose other chips combine.
 */
@Composable
fun <T> ActuaMenuFilterChip(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    default: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        ActuaFilterChip(
            selected = selected != default,
            onClick = { open = true },
            label = { Text(if (selected == default) label else options.firstOrNull { it.first == selected }?.second ?: label) },
            trailingIcon = {
                Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
            },
            modifier = Modifier.semantics { role = Role.DropdownList },
        )
        ActuaDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (value, name) ->
                ActuaDropdownMenuItem(
                    text = { Text(name) },
                    onClick = { open = false; onSelect(value) },
                    selected = value == selected,
                )
            }
        }
    }
}

/** One option to turn on or off on its own: a filter chip in Classic, an extra small toggle button in Expressive. */
@Composable
fun ActuaToggleChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    if (isExpressive()) {
        val size = ButtonDefaults.ExtraSmallContainerHeight
        OutlinedToggleButton(
            checked = selected,
            onCheckedChange = { onClick() },
            modifier = modifier.heightIn(min = size),
            shapes = ToggleButtonDefaults.shapesFor(size),
            contentPadding = ButtonDefaults.contentPaddingFor(size, hasStartIcon = leadingIcon != null),
        ) { ChipButtonContent(label, leadingIcon) }
    } else {
        FilterChip(selected = selected, onClick = onClick, label = label, modifier = modifier, leadingIcon = leadingIcon)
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
    if (isExpressive()) ChipButton(onClick, label, modifier, enabled, leadingIcon, trailingIcon)
    else AssistChip(onClick, label, modifier, enabled, leadingIcon, trailingIcon)
}

@Composable
fun ActuaSuggestionChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: @Composable (() -> Unit)? = null,
) {
    if (isExpressive()) ChipButton(onClick, label, modifier, enabled, icon)
    else SuggestionChip(onClick, label, modifier, enabled, icon)
}

/** The extra small, square, outlined button that takes the place of a chip with a single action. */
@Composable
private fun ChipButton(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val size = ButtonDefaults.ExtraSmallContainerHeight
    OutlinedButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(shape = ButtonDefaults.squareShape, pressedShape = ButtonDefaults.extraSmallPressedShape),
        modifier = modifier.heightIn(min = size),
        enabled = enabled,
        contentPadding = ButtonDefaults.contentPaddingFor(
            size, hasStartIcon = leadingIcon != null, hasEndIcon = trailingIcon != null,
        ),
    ) { ChipButtonContent(label, leadingIcon, trailingIcon) }
}

@Composable
private fun RowScope.ChipButtonContent(
    label: @Composable () -> Unit,
    leadingIcon: @Composable (() -> Unit)?,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val spacing = ButtonDefaults.iconSpacingFor(ButtonDefaults.ExtraSmallContainerHeight)
    leadingIcon?.let {
        it()
        Spacer(Modifier.size(spacing))
    }
    label()
    trailingIcon?.let {
        Spacer(Modifier.size(spacing))
        it()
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
