package com.azimulkabir.actua.ui.transactions

import kotlinx.coroutines.delay
import com.azimulkabir.actua.ui.theme.MotionSpeed
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.ui.components.ActuaChoiceGroup
import com.azimulkabir.actua.ui.components.ActuaMenuItem
import com.azimulkabir.actua.ui.components.ActuaSplitButton
import com.azimulkabir.actua.ui.components.ActuaTonalButton
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive

/** What a transaction is, shown above its amount. */
internal enum class AmountKind(val labelRes: Int) {
    Expense(R.string.transaction_type_expense),
    Income(R.string.transaction_type_income),
    Transfer(R.string.transaction_type_transfer),
}

/** Expense, Income and, when there is another account to move money to, Transfer. */
@Composable
internal fun AmountKindGroup(kind: AmountKind, canTransfer: Boolean, onSelect: (AmountKind) -> Unit) {
    ActuaChoiceGroup(
        options = AmountKind.entries.filter { it != AmountKind.Transfer || canTransfer || kind == it }
            .map { it to stringResource(it.labelRes) },
        selected = kind,
        onSelect = onSelect,
        modifier = Modifier.testTag("amountKind"),
        maxLines = 1,
    )
}

/** The ways to fill the form in at once, as pills under the amount. A null action leaves its pill out. */
@Composable
internal fun EntryShortcuts(onScan: (() -> Unit)?, onDraft: (() -> Unit)?) {
    if (onScan == null && onDraft == null) return
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
    ) {
        onScan?.let { Shortcut(stringResource(R.string.scan_receipt), Icons.Outlined.CameraAlt, it) }
        onDraft?.let { Shortcut(stringResource(R.string.transaction_ai_draft_title), Icons.Outlined.AutoAwesome, it) }
    }
}

@Composable
private fun Shortcut(text: String, icon: ImageVector, onClick: () -> Unit) {
    ActuaTonalButton(onClick = onClick) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(text, Modifier.padding(start = Spacing.sm))
    }
}

/** Save, with "Save and add another" in the menu at its end. */
@Composable
internal fun SaveSplitButton(enabled: Boolean, onSave: () -> Unit, onSaveAndAddAnother: () -> Unit) {
    // The button is down to its check mark for a moment after saving.
    var saves by remember { mutableIntStateOf(0) }
    var saved by remember { mutableStateOf(false) }
    LaunchedEffect(saves) {
        if (saves == 0) return@LaunchedEffect
        saved = true
        delay(SAVED_MILLIS)
        saved = false
    }
    val motion = actuaMotion()
    ActuaSplitButton(
        onClick = { saves++; onSave() },
        menuLabel = stringResource(R.string.transaction_save_options),
        modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
        enabled = enabled,
        opensUp = true,
        menu = { close ->
            ActuaMenuItem(stringResource(R.string.transaction_save_and_add_another), Icons.Outlined.Add) {
                close()
                saves++
                onSaveAndAddAnother()
            }
        },
    ) {
        Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.action_save).takeIf { saved })
        // The words fold away towards the check mark.
        AnimatedVisibility(
            visible = !saved,
            enter = fadeIn(motion.effects(0)) + expandHorizontally(motion.spatial(0)),
            exit = fadeOut(motion.effects(0, MotionSpeed.Fast)) + shrinkHorizontally(motion.effects(0, MotionSpeed.Fast)),
        ) { Text(stringResource(R.string.action_save), Modifier.padding(start = Spacing.sm), maxLines = 1) }
    }
}

/**
 * A part of the form that opens into place when it is added, and closes when [leaving] before [onLeft] takes it away.
 * In Classic it is just there. Sections are told apart by their position only, so change [generation] whenever one is
 * taken away: the sections that moved up then stay as they are.
 */
@Composable
internal fun ArrivingSection(leaving: Boolean, generation: Int, onLeft: () -> Unit, content: @Composable () -> Unit) {
    if (!isExpressive()) {
        content()
        return
    }
    val firstGeneration = remember { generation }
    val state = remember(generation) { MutableTransitionState(generation != firstGeneration) }
    state.targetState = !leaving
    val motion = actuaMotion()
    AnimatedVisibility(
        visibleState = state,
        enter = motion.expandAndReveal(),
        exit = motion.collapseAndConceal(),
    ) { content() }
    val left = leaving && state.isIdle && !state.currentState
    LaunchedEffect(left) { if (left) onLeft() }
}

private const val SAVED_MILLIS = 1_200L
