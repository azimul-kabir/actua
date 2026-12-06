package com.azimulkabir.actua.ui.budget

import com.azimulkabir.actua.model.BudgetCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetCategorySwipeTest {
    @Test
    fun `expense categories with a balance or overspending swipe`() {
        assertTrue(isBudgetSwipeable(BudgetCategory(name = "Food", assigned = 100, spent = 40)))
        assertTrue(isBudgetSwipeable(BudgetCategory(name = "Food", assigned = 100, spent = 140)))
    }

    @Test
    fun `income and empty categories do not swipe`() {
        assertFalse(isBudgetSwipeable(BudgetCategory(name = "Pay", assigned = 0, spent = 0, actualAvailable = 500, isIncome = true)))
        assertFalse(isBudgetSwipeable(BudgetCategory(name = "Food", assigned = 100, spent = 100)))
    }

    @Test
    fun `stored keys round trip and unknown keys fall back`() {
        BudgetSwipeAction.entries.forEach {
            assertEquals(it, BudgetSwipeAction.fromKey(it.key, BudgetSwipeAction.NONE))
        }
        assertEquals(DefaultBudgetSwipeAction, BudgetSwipeAction.fromKey("other", DefaultBudgetSwipeAction))
        assertEquals(DefaultBudgetSwipeAction, BudgetSwipeAction.fromKey(null, DefaultBudgetSwipeAction))
    }
}
