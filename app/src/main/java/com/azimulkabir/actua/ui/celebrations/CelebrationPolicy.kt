package com.azimulkabir.actua.ui.celebrations

import com.azimulkabir.actua.model.BudgetCategory
import com.azimulkabir.actua.model.BudgetGroup
import com.azimulkabir.actua.model.BudgetScheduleFunding
import com.azimulkabir.actua.model.BudgetTarget
import com.azimulkabir.actua.model.CreditCardStatus
import com.azimulkabir.actua.model.LoanStatus
import com.azimulkabir.actua.model.LocalWrites

/** What can be celebrated. [key] is stored, so it must not change. */
enum class Celebration(val key: String) {
    ReadyToBudget("ready_to_budget"),
    Reconciled("reconciled"),
    GoalReached("goal_reached"),
    DebtPaidOff("debt_paid_off"),
    MonthWithinBudget("month_within_budget"),
}

/** How a celebration looks. [key] is stored, so it must not change. */
enum class CelebrationEffect(val key: String) {
    Confetti("confetti"),
    Fireworks("fireworks"),
    Coins("coins");

    companion object {
        fun fromKey(key: String?): CelebrationEffect = entries.firstOrNull { it.key == key } ?: Confetti
    }
}

/** A savings goal's full amount, null when it can't be worked out, and whether the balance covers it. */
data class GoalProgress(val goalCents: Long?, val reached: Boolean)

/** What is still owed on a loan or card, and whether clearing it is worth celebrating. */
data class DebtProgress(val owedCents: Long, val carried: Boolean)

/** The pure rules for when a celebration may start. They only read results that are already computed. */
object CelebrationPolicy {
    /**
     * Ready to budget just reached exactly zero from a non-zero amount, in the same month. A change of
     * month, the first value seen after a screen opens, and budgets that track instead of envelope
     * (no Ready to budget at all, a null amount) never celebrate.
     */
    fun readyToBudgetReachedZero(previousMonth: String?, previous: Long?, month: String, current: Long?): Boolean =
        previousMonth == month && previous != null && previous != 0L && current == 0L

    /**
     * How far a savings goal is, or null for a category without one. Only a balance goal and a
     * by-date target count: a monthly amount or a covered bill is met every month.
     */
    fun goalProgress(category: BudgetCategory, schedules: List<BudgetScheduleFunding> = emptyList()): GoalProgress? {
        if (category.isIncome || !category.usesGoalProgress) return null
        val targets = category.automations.ifEmpty { listOfNotNull(category.target) }
        val saving = targets.any { it.type == BudgetTarget.Type.GOAL || it.type == BudgetTarget.Type.BY_DATE }
        if (!saving && !(targets.isEmpty() && category.longGoal)) return null
        val goal = category.effectiveGoalCents(schedules)?.takeIf { it > 0L }
        return GoalProgress(goal, reached = goal != null && category.balanceCents >= goal)
    }

    /** A goal the category already had is now covered. Adding a goal, or lowering one to the balance, isn't reaching it. */
    fun goalReached(before: GoalProgress?, after: GoalProgress?): Boolean =
        before != null && after != null && !before.reached && after.reached && after.goalCents != null &&
            (before.goalCents == null || after.goalCents >= before.goalCents)

    fun debtProgress(loan: LoanStatus): DebtProgress = DebtProgress(loan.owedCents, carried = true)

    /**
     * A card is only paid off when it owed more than it was charged in this billing cycle and the one
     * before. A card paid in full every month never owes more than that, so its payments stay quiet.
     */
    fun debtProgress(card: CreditCardStatus): DebtProgress {
        val owed = maxOf(0L, -card.balanceCents)
        val recentCharges = maxOf(0L, card.cycleSpendCents) + maxOf(0L, card.previousCycleSpendCents ?: 0L)
        return DebtProgress(owed, carried = card.previousCycleSpendCents != null && owed > recentCharges)
    }

    fun debtPaidOff(before: DebtProgress?, after: DebtProgress?): Boolean =
        before != null && after != null && before.owedCents > 0L && before.carried && after.owedCents == 0L

    /**
     * Whether [currentMonth] is a later budget month than [lastSeenMonth]. The first month ever seen
     * is only remembered, so turning up in a budget for the first time doesn't celebrate.
     */
    fun monthEnded(lastSeenMonth: String?, currentMonth: String): Boolean =
        lastSeenMonth != null && currentMonth > lastSeenMonth

    /** The month was used, and no category in it ended below zero. */
    fun endedWithinBudget(groups: List<BudgetGroup>): Boolean {
        val categories = groups.filterNot { it.isIncome }.flatMap { it.categories }.filterNot { it.isIncome }
        return categories.any { it.assignedCents != 0L || it.spentCents != 0L } && categories.none { it.balanceCents < 0L }
    }

    /** Whether to actually play: a supporter on the Play build who left Celebrations on, with animations enabled. */
    fun shouldPlay(available: Boolean, isSupporter: Boolean, enabled: Boolean, animationScale: Float): Boolean =
        available && isSupporter && enabled && animationScale > 0f
}

/** The figures of one budget month that a celebration may follow. */
data class BudgetMilestones(
    val month: String,
    val toBudgetCents: Long?,
    val goals: Map<String, GoalProgress>,
    val writes: LocalWrites,
)

/** What every tracked loan and credit card owes, by account id. */
data class DebtMilestones(val debts: Map<String, DebtProgress>, val writes: LocalWrites)

/**
 * Compares each load of the budget's figures with the one before and says what was just reached. The
 * first load, another month or budget and a sync only set the baseline. What was already celebrated,
 * or already reached when it was first seen, is remembered so undo and redo don't play it again.
 */
class MilestoneTracker {
    private var budget: BudgetMilestones? = null
    private var debts: DebtMilestones? = null
    private val zeroedFrom = mutableSetOf<Pair<String, Long>>()
    private val reachedGoals = mutableSetOf<Pair<String, String>>()
    private val clearedDebts = mutableSetOf<String>()

    fun onBudget(now: BudgetMilestones): Set<Celebration> {
        val before = budget?.takeIf { it.month == now.month && it.writes.source == now.writes.source }
        budget = now
        val local = before != null && now.writes.movedSince(before.writes)
        val reached = mutableSetOf<Celebration>()
        if (before != null && local &&
            CelebrationPolicy.readyToBudgetReachedZero(before.month, before.toBudgetCents, now.month, now.toBudgetCents) &&
            zeroedFrom.add(now.month to before.toBudgetCents!!)
        ) reached += Celebration.ReadyToBudget
        now.goals.forEach { (id, goal) ->
            val firstTime = goal.reached && reachedGoals.add(now.month to id)
            if (local && firstTime && CelebrationPolicy.goalReached(before?.goals?.get(id), goal)) {
                reached += Celebration.GoalReached
            }
        }
        return reached
    }

    fun onDebts(now: DebtMilestones): Set<Celebration> {
        val before = debts?.takeIf { it.writes.source == now.writes.source }
        debts = now
        val local = before != null && now.writes.movedSince(before.writes)
        val paidOff = now.debts.filter { (id, debt) ->
            local && CelebrationPolicy.debtPaidOff(before?.debts?.get(id), debt) && clearedDebts.add(id)
        }
        return if (paidOff.isEmpty()) emptySet() else setOf(Celebration.DebtPaidOff)
    }
}
