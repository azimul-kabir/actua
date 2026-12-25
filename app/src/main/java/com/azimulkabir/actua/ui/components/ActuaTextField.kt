package com.azimulkabir.actua.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive

/**
 * Material's outlined text field in Classic, with the same arguments, so a screen switches by importing it as
 * `OutlinedTextField`. In Expressive it is a filled, tonal field with its label inside: the corners round and the
 * fill takes on the accent while it is focused, and it shakes once when a save is refused. A null [shape] is the
 * field's own.
 */
@Composable
fun ActuaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    prefix: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape? = null,
) {
    if (!isExpressive()) {
        OutlinedTextField(
            value, onValueChange, modifier, enabled, readOnly, textStyle, label, placeholder, leadingIcon, trailingIcon,
            prefix, suffix, supportingText, isError, visualTransformation, keyboardOptions, keyboardActions, singleLine,
            maxLines, minLines, shape = shape ?: OutlinedTextFieldDefaults.shape,
        )
        return
    }
    val interactionSource = remember { MutableInteractionSource() }
    // Error and help text open the space below a one-line field; a longer one would also animate as it is typed in.
    val sizeMotion = if (singleLine) Modifier.animateContentSize(actuaMotion().effects(0, MotionSpeed.Fast)) else Modifier
    TextField(
        value, onValueChange, modifier.shakeOnRefusedSave(isError, value).then(sizeMotion), enabled, readOnly, textStyle,
        label, placeholder, leadingIcon, trailingIcon, prefix, suffix, supportingText, isError, visualTransformation,
        keyboardOptions, keyboardActions, singleLine, maxLines, minLines, interactionSource,
        shape = shape ?: expressiveFieldShape(interactionSource),
        colors = expressiveFieldColors(),
    )
}

/** The corners of an Expressive text field, rounder while it is focused. */
@Composable
internal fun expressiveFieldShape(interactionSource: InteractionSource): Shape {
    val focused by interactionSource.collectIsFocusedAsState()
    val corner by animateDpAsState(
        if (focused) 20.dp else 12.dp,
        actuaMotion().spatial(0, MotionSpeed.Fast),
        label = "fieldCorner",
    )
    // The spring can pass its target, and a corner can't be negative.
    return RoundedCornerShape(corner.coerceAtLeast(0.dp))
}

/**
 * Material's tonal field colors on a fill that stands out from cards and dialogs, which already use the surface
 * Material picks for the field.
 */
@Composable
internal fun expressiveFieldColors(): TextFieldColors {
    val scheme = MaterialTheme.colorScheme
    val fill = scheme.surfaceContainerHighest
    return TextFieldDefaults.tonalColors().copy(
        unfocusedContainerColor = fill,
        disabledContainerColor = fill.copy(alpha = 0.5f),
        focusedContainerColor = scheme.primary.copy(alpha = 0.12f).compositeOver(fill),
    )
}

/**
 * Shakes the field once, with a reject tap, when it turns into an error without its text changing: that is a save
 * that was refused. An error that appears while typing doesn't shake.
 */
@Composable
private fun Modifier.shakeOnRefusedSave(isError: Boolean, text: String): Modifier {
    val haptics = rememberActuaHaptics()
    val offset = remember { Animatable(0f) }
    var last by remember { mutableStateOf(isError to text) }
    LaunchedEffect(isError, text) {
        val refused = saveWasRefused(last.first, last.second, isError, text)
        last = isError to text
        offset.snapTo(0f)
        if (refused) {
            haptics.reject()
            offset.shake()
        }
    }
    return graphicsLayer { translationX = offset.value.dp.toPx() }
}

/** One short sideways shake, in dp, ending where it started. */
internal suspend fun Animatable<Float, AnimationVector1D>.shake() {
    animateTo(
        0f,
        keyframes {
            durationMillis = 360
            -8f at 60
            7f at 130
            -5f at 200
            3f at 270
        },
    )
}

internal fun saveWasRefused(wasError: Boolean, textBefore: String, isError: Boolean, text: String): Boolean =
    isError && !wasError && text == textBefore
