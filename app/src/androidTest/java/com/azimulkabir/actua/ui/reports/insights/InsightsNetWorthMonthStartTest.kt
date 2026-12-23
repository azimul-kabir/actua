package com.azimulkabir.actua.ui.reports.insights

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.data.home.MonthStartRule
import com.azimulkabir.actua.data.insights.InsightAccount
import com.azimulkabir.actua.data.insights.InsightsData
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class InsightsNetWorthMonthStartTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun forecastEndsWithThePeriodTheMonthStartDaySets() {
        val data = InsightsData(
            transactions = emptyList(),
            accounts = listOf(InsightAccount("chq", "Checking", offBudget = false, closed = false, balanceCents = 100_00)),
            categories = emptyMap(),
            budget = emptyList(),
            schedules = emptyList(),
            today = LocalDate.of(2026, 12, 15),
        )
        compose.setContent {
            MaterialTheme {
                InsightsScreen(
                    data = data,
                    hideDecimals = false,
                    onShowDashboards = {},
                    loadTransactions = { emptyList() },
                    monthStart = MonthStartRule(day = 10),
                )
            }
        }
        compose.onNodeWithTag("insightsTab_NET_WORTH").performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("on Jan 9").fetchSemanticsNodes().isNotEmpty() }
    }
}
