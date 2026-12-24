package com.azimulkabir.actua.screenshots

import com.azimulkabir.actua.data.schedules.ActualScheduleSummary
import com.azimulkabir.actua.data.schedules.ScheduleAmountOp
import com.azimulkabir.actua.data.schedules.ScheduleListItem
import com.azimulkabir.actua.data.schedules.ScheduleStatus
import com.azimulkabir.actua.model.Account
import com.azimulkabir.actua.model.BudgetCategory
import com.azimulkabir.actua.model.BudgetGroup
import com.azimulkabir.actua.model.BudgetOverview
import com.azimulkabir.actua.model.ReportCategory
import com.azimulkabir.actua.model.ReportDashboardPage
import com.azimulkabir.actua.model.ReportPoint
import com.azimulkabir.actua.model.ReportSnapshot
import com.azimulkabir.actua.model.ReportWidget
import com.azimulkabir.actua.model.ReportWidgetKind
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.model.Type

/** An invented household for the screenshot tests. Every date is fixed so the pictures never change with the calendar. */
object SampleBudget {
    const val MONTH = "2026-03"

    val groups = listOf(
        BudgetGroup("Monthly bills", listOf(
            BudgetCategory("Rent", 1_450, 1_450, id = "rent"),
            BudgetCategory("Electricity", 90, 64, id = "electricity"),
            BudgetCategory("Internet", 55, 55, id = "internet"),
        )),
        BudgetGroup("Everyday", listOf(
            BudgetCategory("Groceries", 600, 412, id = "groceries"),
            BudgetCategory("Dining out", 150, 187, id = "dining"),
            BudgetCategory("Transport", 120, 48, id = "transport"),
        )),
        BudgetGroup("Savings", listOf(
            BudgetCategory("Emergency fund", 300, 0, id = "emergency"),
            BudgetCategory("Holiday", 200, 0, id = "holiday"),
        )),
        BudgetGroup("Income", listOf(BudgetCategory("Salary", 0, 0, id = "salary", isIncome = true)), isIncome = true),
    )

    val overview = BudgetOverview(23_500, 296_500, -221_600, 74_900)

    val accounts = listOf(
        Account("Everyday account", 2_340, "checking", id = "everyday"),
        Account("Savings", 8_200, "savings", id = "savings"),
        Account("Credit card", -415, "credit", id = "card"),
        Account("Pension", 31_500, "investment", offBudget = true, id = "pension"),
    )

    val transactions = listOf(
        Transaction("1", "20260318", "Corner Market", "Groceries", "Everyday account", -64, cleared = true, categoryId = "groceries"),
        Transaction("2", "20260318", "City Transit", "Transport", "Everyday account", -12, cleared = false, categoryId = "transport"),
        Transaction("3", "20260317", "Harbour Kitchen", "Dining out", "Credit card", -48, cleared = true,
            notes = "Birthday dinner #family", categoryId = "dining"),
        Transaction("4", "20260316", "Savings", "", "Everyday account", -300, cleared = true,
            type = Type.TRANSFER, transferAccount = "Savings"),
        Transaction("5", "20260315", "Northwind Payroll", "Salary", "Everyday account", 3_200, cleared = true,
            reconciled = true, categoryId = "salary"),
        Transaction("6", "20260314", "Bright Power", "Electricity", "Everyday account", -64, cleared = true, categoryId = "electricity"),
    )

    val upcoming = listOf("Rent", "Internet").map { name ->
        ScheduleListItem(
            ActualScheduleSummary(
                name, name, null, null, null, null, null, null, null, ScheduleAmountOp.APPROXIMATE,
                null, null, false, false, null, null, false, null, null, null,
            ),
            ScheduleStatus.SCHEDULED, "Everyday account", null,
        )
    }

    private val months = listOf("2025-10", "2025-11", "2025-12", "2026-01", "2026-02", "2026-03")

    val reports = ReportSnapshot(
        months = emptyList(), categories = emptyList(), netWorthCents = 4_162_500,
        dashboards = listOf(ReportDashboardPage("main", "Main", listOf(
            ReportWidget(
                "net-worth", ReportWidgetKind.NET_WORTH, "Net worth", valueCents = 4_162_500,
                points = months.mapIndexed { index, month -> ReportPoint(month, 3_600_000L + index * 112_500L) },
            ),
            ReportWidget(
                "spending", ReportWidgetKind.CUSTOM_REPORT, "Spending by category", graphType = "DonutGraph",
                valueCents = 221_600,
                categories = listOf(
                    ReportCategory("Rent", 145_000), ReportCategory("Groceries", 41_200),
                    ReportCategory("Dining out", 18_700), ReportCategory("Electricity", 6_400),
                ),
            ),
        ))),
    )
}
