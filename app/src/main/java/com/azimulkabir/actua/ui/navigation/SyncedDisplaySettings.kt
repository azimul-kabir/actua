package com.azimulkabir.actua.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.azimulkabir.actua.data.ActuaRepository
import com.azimulkabir.actua.data.budget.ActiveBudgetStore
import com.azimulkabir.actua.data.budget.SyncedSettings
import com.azimulkabir.actua.data.home.MonthStartRule
import com.azimulkabir.actua.data.home.MonthStartSync
import com.azimulkabir.actua.data.preferences.BudgetDisplayOptions
import com.azimulkabir.actua.data.preferences.SyncedSettingsBase
import com.azimulkabir.actua.util.suspendRunCatching
import kotlinx.coroutines.delay

/** This device's values of the settings it shares with Actuali, see docs/SETTINGS_SYNC.md. */
internal fun syncedDisplayValues(
    budget: BudgetDisplayOptions,
    hideIncomeGroup: Boolean,
    showRunningBalance: Boolean,
    conventionalAmountEntry: Boolean,
    monthStart: MonthStartRule,
): Map<String, String> = mapOf(
    SyncedSettings.SHOW_HIDDEN_CATEGORIES to budget.showHidden,
    SyncedSettings.SHOW_BUDGET_PROGRESS_BARS to budget.showProgressBars,
    SyncedSettings.SHOW_GROUP_TOTALS to budget.showGroupTotals,
    SyncedSettings.SHOW_BALANCE_PILLS to budget.showBalancePills,
    SyncedSettings.SHOW_GOAL_ICONS to budget.showGoalIcons,
    SyncedSettings.HIDE_INCOME_GROUP to hideIncomeGroup,
    SyncedSettings.SHOW_ACCOUNT_RUNNING_BALANCE to showRunningBalance,
    SyncedSettings.CONVENTIONAL_AMOUNT_ENTRY to conventionalAmountEntry,
).mapValues { it.value.toString() } + (SyncedSettings.MONTH_START to MonthStartSync.encode(monthStart))

/** [budget] with the Budget tab settings in [applied] taken over. */
internal fun BudgetDisplayOptions.withSynced(applied: Map<String, String>): BudgetDisplayOptions {
    fun flag(key: String, current: Boolean) = applied[key]?.toBooleanStrictOrNull() ?: current
    return copy(
        showHidden = flag(SyncedSettings.SHOW_HIDDEN_CATEGORIES, showHidden),
        showProgressBars = flag(SyncedSettings.SHOW_BUDGET_PROGRESS_BARS, showProgressBars),
        showGroupTotals = flag(SyncedSettings.SHOW_GROUP_TOTALS, showGroupTotals),
        showBalancePills = flag(SyncedSettings.SHOW_BALANCE_PILLS, showBalancePills),
        showGoalIcons = flag(SyncedSettings.SHOW_GOAL_ICONS, showGoalIcons),
    )
}

private const val SETTLE_MILLIS = 500L

/**
 * Keeps [local] and the budget's synced settings in step: a setting changed only here is
 * written, one changed elsewhere is handed to [apply]. Runs when the budget data or [local] changes.
 */
@Composable
internal fun SyncDisplaySettingsEffect(
    repository: ActuaRepository,
    budgetId: String?,
    dataVersion: Int,
    local: Map<String, String>,
    /** Called after a changed month start is written: a budget that follows it has to be read again. */
    onMonthStartWritten: () -> Unit,
    apply: (Map<String, String>) -> Unit,
) {
    val context = LocalContext.current
    val store = remember(context) { SyncedSettingsBase(context) }
    val currentApply by rememberUpdatedState(apply)
    val currentOnMonthStartWritten by rememberUpdatedState(onMonthStartWritten)
    LaunchedEffect(repository, budgetId, dataVersion, local) {
        val id = budgetId?.takeIf { repository.isUsingActualBudget } ?: return@LaunchedEffect
        // Stepping the month start day changes [local] on every tap; only the day it settles on is written.
        delay(SETTLE_MILLIS)
        val plan = suspendRunCatching {
            repository.withBackgroundOperation { repository.reconcileSyncedSettings(local, store.load(id)) }
        }.getOrNull() ?: return@LaunchedEffect
        // The switches are stored for the active budget, so a result that lands after a switch is dropped.
        if (ActiveBudgetStore(context).budgetId != id) return@LaunchedEffect
        store.save(id, plan.base)
        if (plan.apply.isNotEmpty()) currentApply(plan.apply)
        if (SyncedSettings.MONTH_START in plan.write) currentOnMonthStartWritten()
    }
}
