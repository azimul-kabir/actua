package com.azimulkabir.actua.data.budget

import com.azimulkabir.actua.data.home.MonthStartSync

/**
 * Settings shared with Actuali through Actual's synced `preferences` table
 * (see docs/SETTINGS_SYNC.md): one row `actuali:setting:<key>` per setting, value `"true"` or `"false"`,
 * except [MONTH_START], which holds a [MonthStartSync] value.
 */
internal object SyncedSettings {
    const val PREFIX = "actuali:setting:"

    const val SHOW_HIDDEN_CATEGORIES = "showHiddenCategories"
    const val SHOW_BUDGET_PROGRESS_BARS = "showBudgetProgressBars"
    const val SHOW_GROUP_TOTALS = "showGroupTotals"
    const val SHOW_BALANCE_PILLS = "showBalancePills"
    const val SHOW_GOAL_ICONS = "showGoalIcons"
    const val HIDE_INCOME_GROUP = "hideIncomeGroup"
    const val SHOW_ACCOUNT_RUNNING_BALANCE = "showAccountRunningBalance"
    const val CONVENTIONAL_AMOUNT_ENTRY = "conventionalAmountEntry"
    const val MONTH_START = "monthStart"

    /**
     * "Budget follows month start day". Not in [keys]: the budget is calculated straight from the synced row, never
     * from a copy on this device, so every device counts the same spending in each month (see [BudgetMonths]).
     */
    const val BUDGET_FOLLOWS_MONTH_START = "budgetFollowsMonthStart"

    val keys: List<String> = listOf(
        SHOW_HIDDEN_CATEGORIES, SHOW_BUDGET_PROGRESS_BARS, SHOW_GROUP_TOTALS, SHOW_BALANCE_PILLS,
        SHOW_GOAL_ICONS, HIDE_INCOME_GROUP, SHOW_ACCOUNT_RUNNING_BALANCE, CONVENTIONAL_AMOUNT_ENTRY, MONTH_START,
    )

    /**
     * What to do with each setting, given this device's value ([local]), the value it last synced
     * ([base]) and the synced rows ([remote]). [apply] is for the device, [write] for the budget,
     * [base] is the new last-synced snapshot. With no row and no history the value is only remembered, so
     * opening a budget never writes to it; a row starts when the user changes the setting.
     */
    data class Plan(val apply: Map<String, String>, val write: Map<String, String>, val base: Map<String, String>)

    fun plan(local: Map<String, String>, base: Map<String, String>, remote: Map<String, String>): Plan {
        val apply = linkedMapOf<String, String>()
        val write = linkedMapOf<String, String>()
        val newBase = linkedMapOf<String, String>()
        for (key in keys) {
            val l = local[key]?.let { normalized(key, it) } ?: continue
            val row = remote[key]
            val r = row?.let { normalized(key, it) }
            val b = base[key]
            when {
                row != null && r == null -> newBase[key] = b ?: l
                r == null -> { if (b != null && b != l) write[key] = l; newBase[key] = l }
                r == l -> newBase[key] = l
                b == null -> { apply[key] = r; newBase[key] = r }
                l != b -> { write[key] = l; newBase[key] = l }
                else -> { apply[key] = r; newBase[key] = r }
            }
        }
        return Plan(apply, write, newBase)
    }

    /** [value] in the one form values are compared and written in, or null when it isn't valid for [key]. */
    private fun normalized(key: String, value: String): String? =
        if (key == MONTH_START) MonthStartSync.decode(value)?.let(MonthStartSync::encode)
        else value.takeIf { it == "true" || it == "false" }
}
