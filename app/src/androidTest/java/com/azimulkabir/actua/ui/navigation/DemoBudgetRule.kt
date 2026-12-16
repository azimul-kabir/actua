package com.azimulkabir.actua.ui.navigation

import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.data.budget.ActiveBudgetStore
import com.azimulkabir.actua.data.budget.BudgetFileManager
import com.azimulkabir.actua.data.budget.DemoBudgetManager
import org.junit.rules.ExternalResource

/**
 * Opens a fresh demo budget for a test and removes it afterwards. Give it a lower `order` than the
 * Compose rule: an `@After` runs while `AppNavigation` is still showing, so deleting the budget there
 * takes the database away from reads in progress.
 */
class DemoBudgetRule : ExternalResource() {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val files = BudgetFileManager(context)
    private val activeBudget = ActiveBudgetStore(context)
    private var previousBudgetId: String? = null

    override fun before() {
        previousBudgetId = activeBudget.budgetId
        deleteDemo()
        DemoBudgetManager.recreate(files)
        activeBudget.budgetId = DemoBudgetManager.BUDGET_ID
    }

    override fun after() {
        activeBudget.budgetId = previousBudgetId
        deleteDemo()
    }

    private fun deleteDemo() {
        runCatching {
            if (files.budgetDirectory(DemoBudgetManager.BUDGET_ID).exists()) files.deleteBudget(DemoBudgetManager.BUDGET_ID)
        }
    }
}
