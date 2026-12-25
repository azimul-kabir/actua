package com.azimulkabir.actua.ui.reports.insights

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.data.budget.model.ActualTransaction
import com.azimulkabir.actua.data.insights.InsightAccount
import com.azimulkabir.actua.data.insights.InsightCategory
import com.azimulkabir.actua.data.insights.InsightsData
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class InsightsIncomeTest {
    @get:Rule val compose = createComposeRule()

    private fun transaction(id: String, cents: Long, category: String) = ActualTransaction(
        id = id, accountId = "chq", date = 20261201, amountCents = cents, payeeId = null, payeeName = null,
        categoryId = category, categoryName = null, notes = null, cleared = true, reconciled = false,
        transferId = null, isParent = false, parentId = null, tombstone = false, sortOrder = null,
        importedPayee = null, scheduleId = null, transferAccountId = null, startingBalance = false,
        categoryIsIncome = category == "pay",
    )

    @Test
    fun incomeListsItsCategoriesAndOpensTheirTransactions() {
        var loaded = emptyList<String>()
        val data = InsightsData(
            transactions = listOf(transaction("salary", 400_000, "pay"), transaction("shop", -5_000, "food")),
            accounts = listOf(InsightAccount("chq", "Checking", offBudget = false, closed = false, balanceCents = 395_000)),
            categories = listOf(
                InsightCategory("pay", "Salary", "in", "Income group", isIncome = true),
                InsightCategory("food", "Groceries", "g", "Everyday", isIncome = false),
            ).associateBy { it.id },
            budget = emptyList(),
            schedules = emptyList(),
            today = LocalDate.of(2026, 12, 15),
        )
        compose.setContent {
            MaterialTheme {
                InsightsScreen(
                    data = data, hideDecimals = false, onShowDashboards = {},
                    loadTransactions = { ids -> loaded = ids; emptyList() },
                )
            }
        }
        compose.onNodeWithTag("insightsTab_SPENDING").performScrollTo().performClick()
        compose.onNodeWithText("Income").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Income").fetchSemanticsNodes().size > 1 }
        compose.onNodeWithTag("insightsList").performScrollToNode(hasText("Salary"))
        compose.onNodeWithText("Groceries").assertDoesNotExist()
        // The comparison with the last period names it again below the list.
        compose.onAllNodesWithText("Salary").onFirst().performScrollTo().performClick()

        compose.waitUntil(5_000) { loaded.isNotEmpty() }
        assertEquals(listOf("salary"), loaded)
    }
}
