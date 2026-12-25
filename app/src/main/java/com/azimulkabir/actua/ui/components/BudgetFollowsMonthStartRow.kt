package com.azimulkabir.actua.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.home.MonthStartRule
import com.azimulkabir.actua.ui.theme.Spacing

/**
 * The switch that makes budget months run from the month start day. It asks before turning on, because amounts then
 * differ from apps that use calendar months, and does nothing while the month start is the calendar month.
 */
@Composable
fun BudgetFollowsMonthStartRow(rule: MonthStartRule, follows: Boolean, onChange: (Boolean) -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    val available = !rule.isCalendarMonth
    // Turning it off stays possible on day 1, so the setting can't get stuck on.
    val enabled = available || follows
    val change = { on: Boolean -> if (on) confirming = true else onChange(false) }
    ActuaListRow(
        title = { Text(stringResource(R.string.budget_follows_month_start), style = MaterialTheme.typography.bodyLarge) },
        subtitle = {
            Text(
                stringResource(if (available) R.string.budget_follows_month_start_description else R.string.budget_follows_month_start_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailing = {
            Spacer(Modifier.width(Spacing.md))
            ActuaSwitch(checked = follows, onCheckedChange = change, enabled = enabled, modifier = Modifier.testTag("budgetFollowsMonthStart"))
        },
        onClick = if (enabled) ({ change(!follows) }) else null,
    )
    if (confirming) AlertDialog(
        onDismissRequest = { confirming = false },
        title = { Text(stringResource(R.string.budget_follows_month_start_confirm_title)) },
        text = { Text(stringResource(R.string.budget_follows_month_start_confirm_body)) },
        confirmButton = {
            TextButton(onClick = { confirming = false; onChange(true) }) { Text(stringResource(R.string.budget_follows_month_start_confirm)) }
        },
        dismissButton = { TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.common_cancel)) } },
    )
}
