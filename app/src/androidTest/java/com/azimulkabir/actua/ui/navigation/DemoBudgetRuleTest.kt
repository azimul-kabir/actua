package com.azimulkabir.actua.ui.navigation

import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.data.budget.ActualBudgetDatabase
import com.azimulkabir.actua.data.budget.BudgetFileManager
import com.azimulkabir.actua.data.budget.DemoBudgetManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The rule waits on [openDemoFiles], which must see a connection even after its files are deleted. */
class DemoBudgetRuleTest {
    @get:Rule val demoBudget = DemoBudgetRule()

    @Test fun openDemoFilesSeesAConnectionUntilItCloses() {
        val files = BudgetFileManager(InstrumentationRegistry.getInstrumentation().targetContext)
        assertEquals(emptyList<String>(), openDemoFiles(files))
        ActualBudgetDatabase.open(files.databaseFile(DemoBudgetManager.BUDGET_ID)).use {
            assertTrue(openDemoFiles(files).isNotEmpty())
            files.deleteBudget(DemoBudgetManager.BUDGET_ID)
            assertTrue(openDemoFiles(files).isNotEmpty())
        }
        assertEquals(emptyList<String>(), openDemoFiles(files))
    }
}
