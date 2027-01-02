package com.azimulkabir.actua.ui.reports.insights

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.data.insights.InsightAccount
import com.azimulkabir.actua.data.insights.InsightsData
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class InsightsAccountsTest {
    @get:Rule val compose = createComposeRule()

    private val data = InsightsData(
        transactions = emptyList(),
        accounts = listOf(
            InsightAccount("chq", "Checking", offBudget = false, closed = false, balanceCents = 100_00),
            InsightAccount("old", "Old savings", offBudget = false, closed = true, balanceCents = 0),
        ),
        categories = emptyMap(),
        budget = emptyList(),
        schedules = emptyList(),
        today = LocalDate.of(2026, 12, 15),
    )

    @Test
    fun aPickedChoiceIsReportedAndShownWhenInsightsOpensAgain() {
        var saved by mutableStateOf<String?>(null)
        var open by mutableStateOf(true)
        compose.setContent {
            MaterialTheme {
                if (open) InsightsScreen(
                    data = data, hideDecimals = false, onShowDashboards = {}, loadTransactions = { emptyList() },
                    savedAccountChoice = saved, onAccountChoiceChange = { saved = it },
                )
            }
        }
        compose.onNodeWithTag("insightsAccounts").performScrollTo().performClick()
        compose.onNodeWithText("All accounts").performClick()
        compose.runOnIdle { assertEquals("all", saved) }

        compose.runOnIdle { open = false }
        compose.waitForIdle()
        compose.runOnIdle { open = true }
        compose.onNodeWithTag("insightsAccounts").assertTextEquals("All accounts")
    }

    @Test
    fun aClosedOrMissingAccountFallsBackToTheBudgetAccounts() {
        var saved by mutableStateOf<String?>("old")
        compose.setContent {
            MaterialTheme {
                InsightsScreen(
                    data = data, hideDecimals = false, onShowDashboards = {}, loadTransactions = { emptyList() },
                    savedAccountChoice = saved,
                )
            }
        }
        compose.onNodeWithTag("insightsAccounts").assertTextEquals("Budget accounts")
        compose.runOnIdle { saved = "deleted" }
        compose.onNodeWithTag("insightsAccounts").assertTextEquals("Budget accounts")
        compose.runOnIdle { saved = "chq" }
        compose.onNodeWithTag("insightsAccounts").assertTextEquals("Checking")
    }
}
