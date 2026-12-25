package com.azimulkabir.actua.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive

/*
 * Material's buttons with the shape change on press that Expressive adds. They take the same arguments as
 * Material's, so a screen switches by importing one under the usual name:
 *
 *     import com.azimulkabir.actua.ui.components.ActuaButton as Button
 *
 * In Classic each one is exactly Material's button. A null shape is the button's own default.
 */

@Composable
fun ActuaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (isExpressive()) {
        Button(onClick, ButtonDefaults.shapes(shape = shape), modifier, enabled, colors, elevation, border,
            contentPadding, interactionSource, content)
    } else {
        Button(onClick, modifier, enabled, shape ?: ButtonDefaults.shape, colors, elevation, border,
            contentPadding, interactionSource, content)
    }
}

@Composable
fun ActuaTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (isExpressive()) {
        FilledTonalButton(onClick, ButtonDefaults.shapes(shape = shape), modifier, enabled, colors, elevation, border,
            contentPadding, interactionSource, content)
    } else {
        FilledTonalButton(onClick, modifier, enabled, shape ?: ButtonDefaults.filledTonalShape, colors, elevation,
            border, contentPadding, interactionSource, content)
    }
}

@Composable
fun ActuaOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (isExpressive()) {
        OutlinedButton(onClick, ButtonDefaults.shapes(shape = shape), modifier, enabled, colors, elevation, border,
            contentPadding, interactionSource, content)
    } else {
        OutlinedButton(onClick, modifier, enabled, shape ?: ButtonDefaults.outlinedShape, colors, elevation, border,
            contentPadding, interactionSource, content)
    }
}

@Composable
fun ActuaTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (isExpressive()) {
        TextButton(onClick, ButtonDefaults.shapes(shape = shape), modifier, enabled, confirmButtonColors(colors), elevation, border,
            contentPadding, interactionSource, content)
    } else {
        TextButton(onClick, modifier, enabled, shape ?: ButtonDefaults.textShape, colors, elevation, border,
            contentPadding, interactionSource, content)
    }
}

/** A text button that deletes or discards something. */
@Composable
fun destructiveTextButtonColors(): ButtonColors =
    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)

@Composable
fun ActuaIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    if (isExpressive()) {
        IconButton(onClick, IconButtonDefaults.shapes(), modifier, enabled, colors, interactionSource, content)
    } else {
        IconButton(onClick, modifier, enabled, colors, interactionSource, content = content)
    }
}

@Composable
fun ActuaTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.filledTonalIconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    if (isExpressive()) {
        FilledTonalIconButton(
            onClick = onClick, shapes = IconButtonDefaults.shapes(), modifier = modifier, enabled = enabled,
            colors = colors, interactionSource = interactionSource, content = content,
        )
    } else {
        FilledTonalIconButton(
            onClick = onClick, modifier = modifier, enabled = enabled, colors = colors,
            interactionSource = interactionSource, content = content,
        )
    }
}

/**
 * A button in the top bar of a tab. In Expressive it has a quiet filled background, so it looks tappable: round when it
 * stands alone, and joined to its neighbours where [position] says there are some, like Material's connected button
 * group. In Classic it is a plain icon button, and so it is when not [filled], for a page with a way back, whose back
 * arrow is plain. Space them with [topBarButtonSpacing].
 */
@Composable
fun ActuaTopBarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    position: GroupPosition = GroupPosition.Only,
    filled: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (!isExpressive() || !filled) {
        ActuaIconButton(onClick, modifier, content = content)
        return
    }
    val connected = when (position) {
        GroupPosition.Only -> null
        GroupPosition.First -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        GroupPosition.Middle -> ButtonGroupDefaults.connectedMiddleButtonShapes()
        GroupPosition.Last -> ButtonGroupDefaults.connectedTrailingButtonShapes()
    }
    FilledTonalIconButton(
        onClick = onClick,
        shapes = connected?.let { IconButtonDefaults.shapes(shape = it.shape, pressedShape = it.pressedShape) }
            ?: IconButtonDefaults.shapes(),
        modifier = modifier.size(48.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        content = content,
    )
}

/** The hairline gap between joined [ActuaTopBarButton]s. Plain ones have no background, so they need none. */
@Composable
fun topBarButtonSpacing(filled: Boolean = true): Arrangement.Horizontal =
    if (isExpressive() && filled) Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween) else Arrangement.Start

/**
 * One choice out of [options] (value to label), full width: Material's segmented buttons in Classic, and a connected
 * button group in Expressive, where the chosen button turns fully round and a pressed one widens.
 * With [scrolls] the Expressive buttons keep the width of their labels and scroll sideways instead.
 */
@Composable
fun <T> ActuaChoiceGroup(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    labelStyle: TextStyle? = null,
    maxLines: Int = Int.MAX_VALUE,
    scrolls: Boolean = false,
) {
    if (!isExpressive()) {
        SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
            options.forEachIndexed { index, (value, label) ->
                SegmentedButton(
                    selected = value == selected,
                    onClick = { onSelect(value) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                ) { Text(label, maxLines = maxLines, style = labelStyle ?: LocalTextStyle.current) }
            }
        }
        return
    }
    val haptics = rememberActuaHaptics()
    val scrollState = rememberScrollState()
    val centers = remember(options.size) { FloatArray(options.size) }
    val selectedIndex = options.indexOfFirst { it.first == selected }
    // Not every choice fits on a narrow screen: centre the selected one so it is never left cut off.
    if (scrolls) LaunchedEffect(selectedIndex, scrollState.viewportSize, scrollState.maxValue) {
        if (scrollState.viewportSize == 0 || selectedIndex < 0) return@LaunchedEffect
        val target = centers[selectedIndex].toInt() - scrollState.viewportSize / 2
        scrollState.animateScrollTo(target.coerceIn(0, scrollState.maxValue))
    }
    Row(
        modifier.fillMaxWidth()
            .then(if (scrolls) Modifier.horizontalScroll(scrollState) else Modifier.height(IntrinsicSize.Min))
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, (value, label) ->
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val weight by animateFloatAsState(
                if (pressed) PRESSED_CHOICE_WEIGHT else 1f, actuaMotion().spatial(0, MotionSpeed.Fast), label = "choiceWidth",
            )
            val checked = value == selected
            ToggleButton(
                checked = checked,
                onCheckedChange = {
                    if (!checked) haptics.choose()
                    onSelect(value)
                },
                enabled = enabled,
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                colors = ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                contentPadding = PaddingValues(horizontal = if (scrolls) Spacing.md else Spacing.sm, vertical = Spacing.sm),
                interactionSource = interaction,
                // One of a group, not a checkbox of its own.
                modifier = (if (scrolls) Modifier.onPlaced { centers[index] = it.positionInParent().x + it.size.width / 2f }
                    else Modifier.weight(weight).fillMaxHeight()).heightIn(min = 48.dp)
                    .semantics { role = Role.RadioButton },
            ) {
                if (scrolls || options.size <= MAX_CHOICES_WITH_CHECK) SelectedCheck(checked)
                Text(
                    label, if (scrolls) Modifier else Modifier.weight(1f, fill = false), maxLines = maxLines, overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center, style = labelStyle ?: LocalTextStyle.current,
                )
            }
        }
    }
}

/** The check mark that grows in beside the chosen label. */
@Composable
internal fun RowScope.SelectedCheck(visible: Boolean) {
    val motion = actuaMotion()
    AnimatedVisibility(
        visible = visible,
        enter = expandHorizontally(motion.spatial(0, MotionSpeed.Fast)) + scaleIn(motion.spatial(0, MotionSpeed.Fast)),
        exit = shrinkHorizontally(motion.effects(0, MotionSpeed.Fast)) + scaleOut(motion.effects(0, MotionSpeed.Fast)),
    ) {
        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.padding(end = Spacing.xs).size(18.dp))
    }
}

private const val PRESSED_CHOICE_WEIGHT = 1.15f
private const val MAX_CHOICES_WITH_CHECK = 3
