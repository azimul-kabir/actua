package com.azimulkabir.actua.data

import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.data.budget.ActiveBudgetStore
import com.azimulkabir.actua.data.budget.BudgetFileManager
import com.azimulkabir.actua.data.insights.SavedReport
import com.azimulkabir.actua.data.insights.SavedReportType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

/** #2204: saved Insights reports are kept in the budget's synced preferences. */
class ActuaRepositorySavedInsightsReportsTest {
    @Test
    fun reportsAreSavedEditedReorderedAndDeleted() = withRepository { repository ->
        assertTrue(repository.savedInsightsReports().reports.isEmpty())
        // Ids that sort the other way round, so the order can only come from the layout row.
        assertTrue(repository.saveInsightsReport(SavedReport("z", SavedReportType.SPENDING, name = "First")))
        assertTrue(repository.saveInsightsReport(SavedReport("a", SavedReportType.NET_WORTH)))
        assertEquals(listOf("z", "a"), repository.savedInsightsReports().reports.map { it.id })

        assertTrue(repository.saveInsightsReport(SavedReport("z", SavedReportType.SPENDING, name = "Renamed")))
        assertTrue(repository.moveInsightsReport("a", up = true))
        assertEquals(listOf("a" to null, "z" to "Renamed"), repository.savedInsightsReports().reports.map { it.id to it.name })

        assertTrue(repository.deleteInsightsReport("a"))
        assertEquals(listOf("z"), repository.savedInsightsReports().reports.map { it.id })
    }

    private fun withRepository(block: (ActuaRepository) -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val files = BudgetFileManager(context)
        val budget = files.createBudget("Saved reports ${UUID.randomUUID()}")
        val previousBudget = ActiveBudgetStore(context).budgetId
        try {
            ActiveBudgetStore(context).budgetId = budget.id
            val repository = ActuaRepository(context)
            try {
                block(repository)
            } finally {
                repository.close()
            }
        } finally {
            ActiveBudgetStore(context).budgetId = previousBudget
            runCatching { files.deleteBudget(budget.id) }
        }
    }
}
