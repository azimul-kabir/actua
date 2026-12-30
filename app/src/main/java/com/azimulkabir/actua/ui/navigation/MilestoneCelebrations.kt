package com.azimulkabir.actua.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.azimulkabir.actua.data.ActuaRepository
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.ui.celebrations.BudgetMilestones
import com.azimulkabir.actua.ui.celebrations.Celebration
import com.azimulkabir.actua.ui.celebrations.CelebrationPolicy
import com.azimulkabir.actua.ui.celebrations.DebtMilestones
import com.azimulkabir.actua.ui.celebrations.LocalCelebrate
import com.azimulkabir.actua.ui.celebrations.MilestoneTracker

/**
 * Celebrates what a change on this device just reached, from the figures the app loads anyway. Kept
 * out of the screens, so opening one can't start anything.
 */
@Composable
internal fun MilestoneCelebrations(
    repository: ActuaRepository,
    budgetMonth: BudgetMonthData?,
    lists: RootListData,
) {
    val celebrate = LocalCelebrate.current
    val context = LocalContext.current
    val tracker = remember(repository) { MilestoneTracker() }
    LaunchedEffect(tracker, budgetMonth) {
        if (budgetMonth == null) return@LaunchedEffect
        val milestones = BudgetMilestones(
            month = budgetMonth.month,
            toBudgetCents = budgetMonth.overview.toBudgetCents,
            goals = budgetMonth.groups.flatMap { it.categories }.mapNotNull { category ->
                val id = category.id ?: return@mapNotNull null
                CelebrationPolicy.goalProgress(category, budgetMonth.scheduleFunding)?.let { id to it }
            }.toMap(),
            writes = budgetMonth.localWrites,
        )
        tracker.onBudget(milestones).forEach(celebrate)
        val budgetId = repository.activeMetadata?.id ?: return@LaunchedEffect
        val preferences = DisplayPreferences(context)
        val current = budgetMonth.months.current()
        val lastSeen = preferences.lastSeenMonth(budgetId)
        if (lastSeen != null && lastSeen >= current.toString()) return@LaunchedEffect
        val ended = CelebrationPolicy.monthEnded(lastSeen, current.toString()) && CelebrationPolicy.endedWithinBudget(
            repository.withBackgroundOperation { repository.budgetGroups(current.minusMonths(1).toString()) },
        )
        preferences.setLastSeenMonth(budgetId, current.toString())
        if (ended) celebrate(Celebration.MonthWithinBudget)
    }
    LaunchedEffect(tracker, lists) {
        if (lists.budgetId == null) return@LaunchedEffect
        val debts = lists.loans.associate { it.accountId to CelebrationPolicy.debtProgress(it) } +
            lists.creditCards.associate { it.accountId to CelebrationPolicy.debtProgress(it) }
        tracker.onDebts(DebtMilestones(debts, lists.localWrites)).forEach(celebrate)
    }
}
