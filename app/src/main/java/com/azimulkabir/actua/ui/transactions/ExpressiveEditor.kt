package com.azimulkabir.actua.ui.transactions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.ui.components.ActuaChoiceGroup
import com.azimulkabir.actua.ui.components.ActuaDropdownMenu
import com.azimulkabir.actua.ui.components.ActuaMenuItem
import com.azimulkabir.actua.ui.components.ActuaTonalButton
import com.azimulkabir.actua.ui.theme.Sizes
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.chevronRotation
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
    var menuOpen by remember { mutableStateOf(false) }
    val chevron by chevronRotation(menuOpen, collapsedDegrees = 180f, expandedDegrees = 0f)
    val height = Sizes.primaryButtonHeight
    val options = stringResource(R.string.transaction_save_options)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(SplitButtonDefaults.Spacing),
    ) {
        SplitButtonDefaults.LeadingButton(
            onClick = onSave,
            modifier = Modifier.weight(1f).height(height),
            enabled = enabled,
            shapes = SplitButtonDefaults.leadingButtonShapesFor(height),
            contentPadding = SplitButtonDefaults.leadingButtonContentPaddingFor(height),
        ) {
            Icon(Icons.Outlined.Check, contentDescription = null)
            Text(stringResource(R.string.action_save), Modifier.padding(start = Spacing.sm))
        }
        Box {
            SplitButtonDefaults.TrailingButton(
                checked = menuOpen,
                onCheckedChange = { menuOpen = it },
                modifier = Modifier.height(height).semantics { contentDescription = options },
                enabled = enabled,
                shapes = SplitButtonDefaults.trailingButtonShapesFor(height),
                contentPadding = SplitButtonDefaults.trailingButtonContentPaddingFor(height),
            ) {
                // Points up, where the menu opens.
                Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.rotate(chevron))
            }
            ActuaDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                ActuaMenuItem(stringResource(R.string.transaction_save_and_add_another), Icons.Outlined.Add) {
                    menuOpen = false
                    onSaveAndAddAnother()
                }
            }
        }
    }
}

/** A part of the form that opens into place when it is added; in Classic it is just there. */
@Composable
internal fun ArrivingSection(content: @Composable () -> Unit) {
    if (!isExpressive()) {
        content()
        return
    }
    AnimatedVisibility(
        visibleState = remember { MutableTransitionState(false).apply { targetState = true } },
        enter = actuaMotion().expandAndReveal(),
    ) { content() }
}
