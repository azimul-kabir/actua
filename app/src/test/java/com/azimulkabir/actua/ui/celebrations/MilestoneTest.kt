package com.azimulkabir.actua.ui.celebrations

import com.azimulkabir.actua.model.BudgetCategory
import com.azimulkabir.actua.model.BudgetGroup
import com.azimulkabir.actua.model.BudgetTarget
import com.azimulkabir.actua.model.CreditCardConfig
import com.azimulkabir.actua.model.CreditCardStatus
import com.azimulkabir.actua.model.LocalWrites
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MilestoneTest {
    private val month = "2026-11"

    private fun category(
        balanceCents: Long,
        target: BudgetTarget? = BudgetTarget(BudgetTarget.Type.GOAL, amountCents = 20_000),
        isIncome: Boolean = false,
        assigned: Int = 0,
    ) = BudgetCategory(
        name = "Holiday", assigned = assigned, spent = 0, id = "holiday", availableCents = balanceCents, target = target, isIncome = isIncome,
    )

    private fun card(balance: Long, cycle: Long, previous: Long?) = CreditCardStatus(
        accountId = "card", accountName = "Card", balanceCents = balance, config = CreditCardConfig(statementDay = 5),
        cycleSpendCents = cycle, availableCreditCents = null, closed = false, previousCycleSpendCents = previous,
    )

    private fun budget(
        writes: Int, toBudget: Long? = 500L, goal: GoalProgress = GoalProgress(20_000, false),
        month: String = this.month, source: Int = 1,
    ) = BudgetMilestones(month, toBudget, mapOf("holiday" to goal), LocalWrites(source, writes))

    private fun debt(writes: Int, owed: Long, carried: Boolean = true) =
        DebtMilestones(mapOf("loan" to DebtProgress(owed, carried)), LocalWrites(1, writes))

    @Test
    fun aGoalIsReachedOnceTheBalanceCoversIt() {
        assertFalse(CelebrationPolicy.goalProgress(category(19_999))!!.reached)
        assertTrue(CelebrationPolicy.goalProgress(category(20_000))!!.reached)
        assertTrue(CelebrationPolicy.goalProgress(category(25_000))!!.reached)
    }

    @Test
    fun aMonthlyAmountOrACoveredBillIsNotASavingsGoal() {
        assertNull(CelebrationPolicy.goalProgress(category(5_000, target = null)))
        assertNull(CelebrationPolicy.goalProgress(category(5_000, BudgetTarget(BudgetTarget.Type.FIXED, amountCents = 5_000))))
        assertNull(CelebrationPolicy.goalProgress(category(5_000, BudgetTarget(BudgetTarget.Type.SCHEDULE))))
        assertNull(CelebrationPolicy.goalProgress(category(20_000, isIncome = true)))
    }

    @Test
    fun addingOrLoweringAGoalIsNotReachingIt() {
        val open = GoalProgress(20_000, false)
        assertTrue(CelebrationPolicy.goalReached(open, GoalProgress(20_000, true)))
        assertFalse("just added", CelebrationPolicy.goalReached(null, GoalProgress(20_000, true)))
        assertFalse("lowered", CelebrationPolicy.goalReached(open, GoalProgress(10_000, true)))
        assertFalse("already reached", CelebrationPolicy.goalReached(GoalProgress(20_000, true), GoalProgress(20_000, true)))
    }

    @Test
    fun aCardPaidInFullEveryMonthIsNotADebtPaidOff() {
        // Last month's statement and this month's charges, all of it recent.
        val monthly = CelebrationPolicy.debtProgress(card(-90_000, cycle = 30_000, previous = 60_000))
        assertFalse(CelebrationPolicy.debtPaidOff(monthly, CelebrationPolicy.debtProgress(card(0, 30_000, 60_000))))
        val carried = CelebrationPolicy.debtProgress(card(-90_001, cycle = 30_000, previous = 60_000))
        assertTrue(CelebrationPolicy.debtPaidOff(carried, CelebrationPolicy.debtProgress(card(0, 30_000, 60_000))))
        assertFalse("not cleared", CelebrationPolicy.debtPaidOff(carried, CelebrationPolicy.debtProgress(card(-1, 30_000, 60_000))))
        assertFalse("unknown charges", CelebrationPolicy.debtProgress(card(-90_000, 0, null)).carried)
    }

    @Test
    fun aMonthEndsOnceAndNotOnTheFirstVisit() {
        assertFalse(CelebrationPolicy.monthEnded(null, "2026-12"))
        assertFalse(CelebrationPolicy.monthEnded("2026-12", "2026-12"))
        assertFalse(CelebrationPolicy.monthEnded("2026-12", "2026-11"))
        assertTrue(CelebrationPolicy.monthEnded("2026-12", "2027-01"))
    }

    @Test
    fun aMonthWithinBudgetWasUsedAndHasNothingOverspent() {
        fun month(vararg categories: BudgetCategory) = listOf(BudgetGroup("Bills", categories.toList()))
        assertTrue(CelebrationPolicy.endedWithinBudget(month(category(0, null, assigned = 50), category(10, null))))
        assertFalse("overspent", CelebrationPolicy.endedWithinBudget(month(category(0, null, assigned = 50), category(-1, null))))
        assertFalse("never used", CelebrationPolicy.endedWithinBudget(month(category(0, null))))
        assertFalse("no categories", CelebrationPolicy.endedWithinBudget(emptyList()))
    }

    @Test
    fun aChangeMadeHereCelebratesWhatItReached() {
        val tracker = MilestoneTracker()
        assertEquals(emptySet<Celebration>(), tracker.onBudget(budget(writes = 0)))
        assertEquals(
            setOf(Celebration.ReadyToBudget, Celebration.GoalReached),
            tracker.onBudget(budget(writes = 1, toBudget = 0, goal = GoalProgress(20_000, true))),
        )
    }

    @Test
    fun aSyncOnlySetsTheBaseline() {
        val tracker = MilestoneTracker()
        tracker.onBudget(budget(writes = 3))
        val reached = budget(writes = 3, toBudget = 0, goal = GoalProgress(20_000, true))
        assertEquals(emptySet<Celebration>(), tracker.onBudget(reached))
        assertEquals(emptySet<Celebration>(), tracker.onBudget(reached.copy(writes = LocalWrites(1, 4))))
    }

    @Test
    fun anotherMonthOrBudgetOnlySetsTheBaseline() {
        val reached = GoalProgress(20_000, true)
        val byMonth = MilestoneTracker().apply { onBudget(budget(writes = 1)) }
        assertEquals(emptySet<Celebration>(), byMonth.onBudget(budget(writes = 2, toBudget = 0, goal = reached, month = "2026-12")))
        val byBudget = MilestoneTracker().apply { onBudget(budget(writes = 1)) }
        assertEquals(emptySet<Celebration>(), byBudget.onBudget(budget(writes = 2, toBudget = 0, goal = reached, source = 2)))
    }

    @Test
    fun undoAndRedoDoNotPlayAgain() {
        val tracker = MilestoneTracker()
        val before = budget(writes = 0)
        val after = budget(writes = 1, toBudget = 0, goal = GoalProgress(20_000, true))
        tracker.onBudget(before)
        assertEquals(2, tracker.onBudget(after).size)
        tracker.onBudget(before.copy(writes = LocalWrites(1, 2)))
        assertEquals(emptySet<Celebration>(), tracker.onBudget(after.copy(writes = LocalWrites(1, 3))))
    }

    @Test
    fun undoingASpendFromAReachedGoalStaysQuiet() {
        val tracker = MilestoneTracker()
        tracker.onBudget(budget(writes = 0, goal = GoalProgress(20_000, true)))
        tracker.onBudget(budget(writes = 1, goal = GoalProgress(20_000, false)))
        assertEquals(emptySet<Celebration>(), tracker.onBudget(budget(writes = 2, goal = GoalProgress(20_000, true))))
    }

    @Test
    fun aDebtIsCelebratedOnceWhenAPaymentHereClearsIt() {
        val tracker = MilestoneTracker()
        assertEquals("already clear", emptySet<Celebration>(), tracker.onDebts(debt(writes = 0, owed = 5_000)))
        assertEquals(setOf(Celebration.DebtPaidOff), tracker.onDebts(debt(writes = 1, owed = 0)))
        tracker.onDebts(debt(writes = 2, owed = 5_000))
        assertEquals("redo", emptySet<Celebration>(), tracker.onDebts(debt(writes = 3, owed = 0)))
        val synced = MilestoneTracker().apply { onDebts(debt(writes = 1, owed = 5_000)) }
        assertEquals("sync", emptySet<Celebration>(), synced.onDebts(debt(writes = 1, owed = 0)))
    }

    @Test
    fun anUnknownEffectFallsBackToConfetti() {
        assertEquals(CelebrationEffect.Confetti, CelebrationEffect.fromKey(null))
        assertEquals(CelebrationEffect.Confetti, CelebrationEffect.fromKey("streamers"))
        CelebrationEffect.entries.forEach { assertEquals(it, CelebrationEffect.fromKey(it.key)) }
    }
}
