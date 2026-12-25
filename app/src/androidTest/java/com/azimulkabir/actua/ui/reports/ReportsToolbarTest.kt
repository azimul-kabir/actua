package com.azimulkabir.actua.ui.reports

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import androidx.compose.ui.unit.Dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.model.ReportDashboardPage
import com.azimulkabir.actua.model.ReportSnapshot
import com.azimulkabir.actua.model.ReportWidget
import com.azimulkabir.actua.model.ReportWidgetKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@RunWith(AndroidJUnit4::class)
class ReportsToolbarTest {
    @get:Rule val compose = createComposeRule()

    @Test fun shortPeriodStaysCenteredAndReachableOnANarrowScreen() {
        val widget = ReportWidget("note", ReportWidgetKind.MARKDOWN, "Fixture", markdown = "Demo")
        val page = ReportDashboardPage("overview", "Overview", listOf(widget))
        compose.setContent {
            MaterialTheme {
                Box(Modifier.requiredWidth(320.dp)) {
                    ReportsScreen(
                        snapshot = ReportSnapshot(emptyList(), emptyList(), 0, dashboards = listOf(page)),
                        hideDecimalPlaces = false,
                        loadDashboardPeriod = { _, _ -> listOf(widget) },
                    )
                }
            }
        }

        val configuration = InstrumentationRegistry.getInstrumentation().targetContext.resources.configuration
        val formatter = DateTimeFormatter.ofPattern("MMM yyyy", configuration.locales[0])
        val current = YearMonth.now()
        val selector = compose.onNodeWithTag("dashboardPeriodPicker")
        val toolbar = compose.onNodeWithTag("reportsToolbar").getUnclippedBoundsInRoot()
        val period = selector.getUnclippedBoundsInRoot()
        val manage = compose.onNodeWithTag("dashboardReorderCardsButton")
        val add = compose.onNodeWithTag("reportsAddButton")

        compose.onNodeWithContentDescription("Search Actua").assertDoesNotExist()
        compose.onNodeWithText(current.format(formatter)).assertIsDisplayed()
        assertEquals((toolbar.left + toolbar.right).value / 2, (period.left + period.right).value / 2, 1f)
        assertTrue(manage.getUnclippedBoundsInRoot().right < period.left)
        assertTrue(add.getUnclippedBoundsInRoot().left > period.right)

        compose.onNodeWithTag("dashboardPeriodPrevious").performClick()
        compose.onNodeWithText(current.minusMonths(1).format(formatter)).assertIsDisplayed()
        compose.onNodeWithTag("dashboardPeriodCurrent").performClick()
        compose.onNodeWithText(current.format(formatter)).assertIsDisplayed()
        selector.performClick()
        compose.onNodeWithText("Choose period").assertIsDisplayed()
    }

    private fun setExpressiveReports(width: Dp, onShowInsights: () -> Unit = {}) {
        val widget = ReportWidget("note", ReportWidgetKind.MARKDOWN, "Fixture", markdown = "Demo")
        val page = ReportDashboardPage("overview", "Overview", listOf(widget))
        compose.setContent {
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive) {
                MaterialTheme {
                    Box(Modifier.requiredWidth(width)) {
                        ReportsScreen(
                            snapshot = ReportSnapshot(emptyList(), emptyList(), 0, dashboards = listOf(page)),
                            hideDecimalPlaces = false,
                            loadDashboardPeriod = { _, _ -> listOf(widget) },
                            onShowInsights = onShowInsights,
                        )
                    }
                }
            }
        }
    }

    @Test fun newDesignPutsThePeriodInOneRowWithTheButtonsAndSwitchesToInsights() {
        var switched = false
        setExpressiveReports(400.dp) { switched = true }

        val period = compose.onNodeWithTag("dashboardPeriodPicker").getUnclippedBoundsInRoot()
        val switch = compose.onNodeWithTag("reportsInsightsButton")
        val button = switch.getUnclippedBoundsInRoot()
        assertTrue(button.left > period.right)
        assertEquals((button.top + button.bottom).value / 2, (period.top + period.bottom).value / 2, 1f)
        compose.onNodeWithText("Reports").assertDoesNotExist()

        switch.performClick()
        compose.runOnIdle { assertTrue(switched) }
    }

    @Test fun newDesignMovesThePeriodBelowTheTitleOnANarrowScreen() {
        setExpressiveReports(320.dp)

        val period = compose.onNodeWithTag("dashboardPeriodPicker").getUnclippedBoundsInRoot()
        val button = compose.onNodeWithTag("reportsInsightsButton").getUnclippedBoundsInRoot()
        assertTrue(period.top >= button.bottom)
        compose.onNodeWithText("Reports").assertIsDisplayed()
    }

    @Test fun savedReportsKeepTheirOwnDateFilters() {
        compose.setContent {
            MaterialTheme {
                ReportsScreen(
                    snapshot = ReportSnapshot(
                        emptyList(), emptyList(), 0,
                        dashboards = listOf(ReportDashboardPage("saved-reports", "Saved Reports", emptyList())),
                    ),
                    hideDecimalPlaces = false,
                    loadDashboardPeriod = { _, _ -> emptyList() },
                )
            }
        }

        compose.onNodeWithTag("dashboardPeriodNavigator").assertDoesNotExist()
        compose.onNodeWithContentDescription("Search Actua").assertDoesNotExist()
        compose.onNodeWithText("As saved").assertIsDisplayed()
        compose.onNodeWithTag("reportsAddButton").assertIsDisplayed()
    }
}
