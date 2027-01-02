package com.azimulkabir.actua.ui.reports

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.data.budget.model.ActualCategory
import com.azimulkabir.actua.data.budget.model.ActualCategoryGroup
import com.azimulkabir.actua.data.budget.model.ActualTransaction
import com.azimulkabir.actua.data.home.MonthStartRule
import com.azimulkabir.actua.data.reports.CoreReportEngine
import com.azimulkabir.actua.data.reports.DashboardPageRow
import com.azimulkabir.actua.data.reports.DashboardWidgetRow
import com.azimulkabir.actua.model.ReportDashboardPage
import com.azimulkabir.actua.model.ReportRange
import com.azimulkabir.actua.model.ReportSnapshot
import com.azimulkabir.actua.model.ReportWidget
import com.azimulkabir.actua.model.ReportWidgetKind
import com.azimulkabir.actua.model.SankeyDiagram
import com.azimulkabir.actua.model.SankeyDiagramLink
import com.azimulkabir.actua.model.SankeyDiagramNode
import com.azimulkabir.actua.model.SankeyLayer
import com.azimulkabir.actua.model.SankeyNodeRole
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class IncomeBreakdownReportTest {
    @get:Rule val compose = createComposeRule()

    @Test fun aSyncedPlaceholderOpensAnIncomeBreakdownWithPayPeriodPresets() {
        val row = DashboardWidgetRow(
            "breakdown", "markdown-card",
            """{"content":"placeholder — extension will render here","name":"Income Breakdown"}""",
        )
        val group = ActualCategoryGroup(
            "living", "Living", false, false, 0.0,
            listOf(ActualCategory("rent", "Rent", "living", false, false, 0.0)),
        )
        val rent = ActualTransaction(
            id = "rent-current", accountId = "checking", date = 20260501, amountCents = -50_00,
            payeeId = null, payeeName = null, categoryId = "rent", categoryName = "Rent", notes = null,
            cleared = true, reconciled = false, transferId = null, isParent = false, parentId = null,
            tombstone = false, sortOrder = null, importedPayee = null, scheduleId = null, transferAccountId = null,
        )
        fun dashboards(range: ReportRange? = null) = CoreReportEngine.dashboards(
            listOf(DashboardPageRow("page", "Dashboard")), widgets = { listOf(row) },
            transactions = listOf(rent, rent.copy(id = "rent-prior", date = 20260401)),
            accounts = emptyList(), groups = listOf(group), today = LocalDate.of(2026, 5, 20),
            monthStart = MonthStartRule(25), range = range,
        )
        val snapshot = ReportSnapshot(emptyList(), emptyList(), 0, dashboards())

        compose.setContent {
            MaterialTheme {
                ReportsScreen(
                    snapshot = snapshot, hideDecimalPlaces = false,
                    loadWidgetForRange = { _, range -> dashboards(range).single().widgets.single() },
                )
            }
        }

        compose.onNodeWithText("2026-04-25 - 2026-05-24").assertIsDisplayed()
        compose.onNodeWithContentDescription("Expand chart").performClick()
        compose.onNodeWithText("This month").assertIsDisplayed()
        compose.onNodeWithText("Last month").performClick()
        compose.onNodeWithText("2026-03-25 - 2026-04-24").assertIsDisplayed()
        compose.onNodeWithText("Spending").assertIsDisplayed()
    }

    @Test fun leavingOutOffBudgetTransfersChangesTheExpandedReportAndEveryRange() {
        val full = ReportWidget(
            "breakdown", ReportWidgetKind.SANKEY, "Income Breakdown", valueCents = 900_00, comparisonCents = 600_00,
            subtitle = "With transfers", sourceType = "income-breakdown", sankey = diagram(600_00),
        )
        val report = full.copy(
            withoutOffBudgetTransfers = full.copy(
                subtitle = "Without transfers", comparisonCents = 400_00, sankey = diagram(400_00),
            ),
        )
        var leaveOut by mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                ReportsScreen(
                    snapshot = ReportSnapshot(emptyList(), emptyList(), 0, listOf(ReportDashboardPage("page", "Dashboard", listOf(report)))),
                    hideDecimalPlaces = false,
                    loadWidgetForRange = { _, _ ->
                        report.copy(
                            subtitle = "Ranged with", withoutOffBudgetTransfers = report.withoutOffBudgetTransfers!!.copy(subtitle = "Ranged without"),
                        )
                    },
                    incomeBreakdownLeavesOutTransfers = leaveOut,
                    onIncomeBreakdownLeavesOutTransfersChange = { leaveOut = it },
                )
            }
        }

        compose.onNodeWithContentDescription("Expand chart").performClick()
        compose.onNodeWithTag("leaveOutOffBudgetTransfers").assertIsOff().performClick()
        compose.onNodeWithTag("leaveOutOffBudgetTransfers").assertIsOn()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Without transfers").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Last month").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Ranged without").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun diagram(cents: Long) = SankeyDiagram(
        nodes = listOf(
            SankeyDiagramNode("income", "Income", SankeyLayer.BUDGET, SankeyNodeRole.POOL, 0, cents, 1.0),
            SankeyDiagramNode("category-rent", "Rent", SankeyLayer.CATEGORY, SankeyNodeRole.NORMAL, 1, cents, 1.0),
        ),
        links = listOf(SankeyDiagramLink(0, 1, cents, colorFromSource = false)),
        columnLayers = listOf(SankeyLayer.BUDGET, SankeyLayer.CATEGORY),
    )
}
