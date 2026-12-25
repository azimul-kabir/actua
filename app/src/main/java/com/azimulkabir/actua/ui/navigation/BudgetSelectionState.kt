package com.azimulkabir.actua.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.azimulkabir.actua.data.budget.BudgetMonths
import java.time.YearMonth

/** Flow state retains its original navigation-composition lifetime and saveability. */
internal class BudgetSelectionState(
    val budgetMonth: MutableState<String>,
    val activeBudgetCategory: MutableState<String?>,
    val reopenBudgetCategory: MutableState<String?>,
    val transactionsReturnCategory: MutableState<String?>,
    val editingAutomationCategory: MutableState<String?>,
)

@Composable
internal fun rememberBudgetSelectionState(
    /** The budget month to start on, `yyyy-MM`. */
    currentMonth: () -> String = { YearMonth.now().toString() },
): BudgetSelectionState =
    BudgetSelectionState(
        budgetMonth = rememberSaveable {
            mutableStateOf(currentMonth())
        },
        activeBudgetCategory = rememberSaveable { mutableStateOf<String?>(null) },
        reopenBudgetCategory = rememberSaveable { mutableStateOf<String?>(null) },
        transactionsReturnCategory = rememberSaveable { mutableStateOf<String?>(null) },
        editingAutomationCategory = rememberSaveable { mutableStateOf<String?>(null) },
    )

/**
 * Keeps the Budget tab on the month under way when what counts as that month changes: "Budget follows month start
 * day" is switched, its start day changes, or another budget opens. A month the user browsed to stays.
 */
@Composable
internal fun KeepCurrentBudgetMonthEffect(budgetMonth: MutableState<String>, months: BudgetMonths?) {
    var lastCurrent by rememberSaveable { mutableStateOf(budgetMonth.value) }
    LaunchedEffect(months) {
        val current = months?.current()?.toString() ?: return@LaunchedEffect
        if (budgetMonth.value == lastCurrent) budgetMonth.value = current
        lastCurrent = current
    }
}
