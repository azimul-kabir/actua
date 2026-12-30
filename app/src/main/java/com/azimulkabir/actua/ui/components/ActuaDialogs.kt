package com.azimulkabir.actua.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.azimulkabir.actua.R
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive

/*
 * Material's dialogs and sheets, imported under their usual names like the buttons in ActuaButtons.kt. In Classic
 * each one is exactly Material's.
 */

/**
 * In Expressive the title is emphasized, the dialog springs up from its centre, and a text button given as the
 * [confirmButton] stands on a tonal pill of its own color, so a delete stays red.
 */
@Composable
fun ActuaAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    if (!isExpressive()) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            confirmButton = confirmButton,
            modifier = modifier,
            dismissButton = dismissButton,
            icon = icon,
            title = title,
            text = text,
            properties = properties,
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = { ConfirmSlot(confirmButton) },
        modifier = modifier.springIn(),
        dismissButton = dismissButton,
        icon = icon,
        title = title?.let { { ProvideTextStyle(MaterialTheme.typography.headlineSmallEmphasized, it) } },
        text = text,
        properties = properties,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActuaDatePickerDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (isExpressive()) {
        DatePickerDialog(
            onDismissRequest = onDismissRequest,
            confirmButton = { ConfirmSlot(confirmButton) },
            modifier = Modifier.springIn(),
            dismissButton = dismissButton,
            content = content,
        )
    } else {
        DatePickerDialog(
            onDismissRequest = onDismissRequest,
            confirmButton = confirmButton,
            dismissButton = dismissButton,
            content = content,
        )
    }
}

/** In Expressive the top corners are rounder. The spring and the predictive back shrink come from Material. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActuaModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = if (isExpressive()) ExpressiveSheetShape else BottomSheetDefaults.ExpandedShape,
        content = content,
    )
}

private val ExpressiveSheetShape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp)

/** Whether the caller is the confirm button of an Expressive dialog. */
private val LocalConfirmSlot = compositionLocalOf { false }

@Composable
private fun ConfirmSlot(button: @Composable () -> Unit) {
    LeaveQuickly()
    CompositionLocalProvider(LocalConfirmSlot provides true, content = button)
}

/**
 * Shrinks and fades the dialog this is called in as it closes. A dialog leaves the composition the moment it is
 * dismissed, so its window does this rather than Compose. [springIn] is its way in, so the window has none.
 */
@Composable
private fun LeaveQuickly() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    SideEffect { window.setWindowAnimations(R.style.Animation_Actua_ExpressiveDialog) }
}

/** Puts an Expressive dialog's confirm button on a pale pill of its own color. Other buttons keep [colors]. */
@Composable
internal fun confirmButtonColors(colors: ButtonColors): ButtonColors {
    if (!LocalConfirmSlot.current) return colors
    return colors.copy(
        containerColor = colors.contentColor.copy(alpha = 0.12f),
        disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
    )
}

/** Fades in while springing from slightly small to full size, once, as the dialog opens. */
@Composable
private fun Modifier.springIn(): Modifier {
    val motion = actuaMotion()
    val scale = remember { Animatable(0.9f) }
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, motion.spatial(0, MotionSpeed.Fast)) }
    LaunchedEffect(Unit) { alpha.animateTo(1f, motion.effects(0, MotionSpeed.Fast)) }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        this.alpha = alpha.value
    }
}
