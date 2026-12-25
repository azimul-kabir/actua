package com.azimulkabir.actua.ui.reports.insights

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.data.insights.InsightAccount
import com.azimulkabir.actua.data.insights.InsightsData
import com.azimulkabir.actua.ui.theme.ActuaTheme
import com.azimulkabir.actua.ui.theme.DesignStyle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class InsightsPeriodTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun arrowsAndPickerWorkInTheExpressiveDesign() = arrowsAndPickerShowEarlierPeriods(DesignStyle.Expressive)

    @Test
    fun arrowsAndPickerShowEarlierPeriodsAndOneTapReturnsToNow() = arrowsAndPickerShowEarlierPeriods(DesignStyle.Classic)

    private fun arrowsAndPickerShowEarlierPeriods(design: DesignStyle) {
        val data = InsightsData(
            transactions = emptyList(),
            accounts = listOf(InsightAccount("chq", "Checking", offBudget = false, closed = false, balanceCents = 100_00)),
            categories = emptyMap(),
            budget = emptyList(),
            schedules = emptyList(),
            today = LocalDate.of(2026, 12, 15),
        )
        compose.setContent {
            ActuaTheme(design = design) {
                InsightsScreen(data = data, hideDecimals = false, onShowDashboards = {}, loadTransactions = { emptyList() })
            }
        }
        val shown = compose.onNodeWithTag("insightsPeriodPicker")
        shown.assertTextEquals("December 2026")
        compose.onNodeWithTag("insightsPeriodNext").assertIsNotEnabled()

        compose.onNodeWithTag("insightsPeriodPrevious").performClick()
        shown.assertTextEquals("November 2026")
        compose.onNodeWithTag("insightsPeriodCurrent").performClick()
        shown.assertTextEquals("December 2026")
        compose.onNodeWithTag("insightsPeriodCurrent").assertDoesNotExist()

        shown.performClick()
        compose.onNodeWithText("Feb").performClick()
        shown.assertTextEquals("February 2026")

        shown.performClick()
        compose.onNodeWithText("Year").performClick()
        compose.onNodeWithText("Show 2026").performClick()
        shown.assertTextEquals("2026")
        compose.onNodeWithTag("insightsPeriodPrevious").performClick()
        shown.assertTextEquals("2025")

        // Net worth has no period of its own.
        compose.onNodeWithText("Net worth").performScrollTo().performClick()
        shown.assertDoesNotExist()
        compose.onNodeWithText("Insights").assertExists()
    }
}
