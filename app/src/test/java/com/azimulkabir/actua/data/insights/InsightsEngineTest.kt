package com.azimulkabir.actua.data.insights

import com.azimulkabir.actua.data.budget.BudgetMonths
import com.azimulkabir.actua.data.budget.model.ActualTransaction
import com.azimulkabir.actua.data.home.MonthStartRule
import com.azimulkabir.actua.data.home.StartDayAdjustment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class InsightsEngineTest {
    private val today = LocalDate.of(2026, 12, 15)

    private val accounts = listOf(
        InsightAccount("chq", "Chequing", offBudget = false, closed = false, balanceCents = 412_000),
        InsightAccount("card", "Credit card", offBudget = false, closed = false, balanceCents = -129_000),
        InsightAccount("inv", "Investments", offBudget = true, closed = false, balanceCents = 2_240_000),
    )

    private val categories = listOf(
        InsightCategory("food", "Groceries", "g1", "Everyday", false),
        InsightCategory("dine", "Dining", "g1", "Everyday", false),
        InsightCategory("rent", "Housing", "g2", "Bills", false),
        InsightCategory("pay", "Salary", "inc", "Income", true),
    ).associateBy { it.id }

    private var nextId = 0

    private fun tx(
        date: Int, cents: Long, category: String? = null, account: String = "chq", payee: String? = null,
        transferTo: String? = null, notes: String? = null, startingBalance: Boolean = false,
    ) = ActualTransaction(
        id = "t${nextId++}", accountId = account, date = date, amountCents = cents,
        payeeId = payee, payeeName = payee, categoryId = category, categoryName = categories[category]?.name,
        notes = notes, cleared = true, reconciled = false, transferId = null, isParent = false, parentId = null,
        tombstone = false, sortOrder = null, importedPayee = null, scheduleId = null,
        transferAccountId = transferTo, startingBalance = startingBalance,
        categoryIsIncome = category?.let { categories[it]?.isIncome },
    )

    private fun budgetLine(id: String, name: String, budgeted: Long, spent: Long, carriedIn: Long = 0) =
        InsightBudgetLine(id, name, budgeted, spent, budgeted + spent + carriedIn)

    private fun engine(
        transactions: List<ActualTransaction>,
        budget: List<InsightBudgetLine> = emptyList(),
        schedules: List<InsightSchedule> = emptyList(),
        accountIds: Set<String>? = null,
    ) = InsightsEngine(InsightsData(transactions, accounts, categories, budget, schedules, today), accountIds)

    @Test
    fun `month outlook follows a budget that starts on payday`() {
        // Today is Dec 15, so with day 25 the budget month runs Nov 25 - Dec 24.
        val data = InsightsData(
            listOf(tx(20261124, -9_000, "dine"), tx(20261125, -5_000, "dine"), tx(20261201, -5_000, "dine"), tx(20261210, -5_000, "dine")),
            accounts, categories, listOf(budgetLine("dine", "Dining", 20_000, -15_000)), emptyList(), today,
            BudgetMonths(MonthStartRule(25)),
        )
        val outlook = InsightsEngine(data).monthOutlook()
        assertEquals(10, outlook.daysLeft) // the 15th through the 24th
        assertEquals(500L, outlook.safePerDayCents)
        // 15,000 in 21 days uses up 20,000 on day 28, Dec 22.
        assertEquals(LocalDate.of(2026, 12, 22), outlook.warnings.single().runsOut)
    }

    @Test
    fun `periods cover this month, three months and the year, against the same span before`() {
        assertEquals(LocalDate.of(2026, 12, 1)..today, InsightsPeriod.THIS_MONTH.range(today))
        assertEquals(LocalDate.of(2026, 11, 1)..LocalDate.of(2026, 11, 15), InsightsPeriod.THIS_MONTH.previous(today))
        assertEquals(LocalDate.of(2026, 10, 1)..today, InsightsPeriod.LAST_3_MONTHS.range(today))
        assertEquals(LocalDate.of(2026, 7, 1)..LocalDate.of(2026, 9, 15), InsightsPeriod.LAST_3_MONTHS.previous(today))
        assertEquals(LocalDate.of(2026, 1, 1)..today, InsightsPeriod.YEAR_TO_DATE.range(today))
        assertEquals(LocalDate.of(2025, 1, 1)..LocalDate.of(2025, 12, 15), InsightsPeriod.YEAR_TO_DATE.previous(today))
    }

    @Test
    fun `an earlier period covers whole months and compares with the whole period before`() {
        val current = YearMonth.of(2026, 12)
        val november = InsightsWindow(InsightsPeriod.THIS_MONTH).shifted(-1, current)
        assertEquals(YearMonth.of(2026, 11), november.month)
        assertEquals(LocalDate.of(2026, 11, 1)..LocalDate.of(2026, 11, 30), november.range(today))
        assertEquals(LocalDate.of(2026, 10, 1)..LocalDate.of(2026, 10, 31), november.previous(today))
        assertEquals(InsightsWindow(InsightsPeriod.THIS_MONTH), november.shifted(1, current))

        val threeMonths = InsightsWindow(InsightsPeriod.LAST_3_MONTHS).shifted(-1, current)
        assertEquals(LocalDate.of(2026, 7, 1)..LocalDate.of(2026, 9, 30), threeMonths.range(today))
        assertEquals(LocalDate.of(2026, 4, 1)..LocalDate.of(2026, 6, 30), threeMonths.previous(today))

        val lastYear = InsightsWindow(InsightsPeriod.YEAR_TO_DATE).shifted(-1, current)
        assertEquals(LocalDate.of(2025, 1, 1)..LocalDate.of(2025, 12, 31), lastYear.range(today))
        assertEquals(LocalDate.of(2024, 1, 1)..LocalDate.of(2024, 12, 31), lastYear.previous(today))
        assertTrue(lastYear.shifted(1, current).isCurrent)
        assertTrue(InsightsWindow.ending(InsightsPeriod.THIS_MONTH, YearMonth.of(2027, 2), current).isCurrent)
    }

    @Test
    fun `an earlier period follows the month start day`() {
        val rule = MonthStartRule(day = 10)
        val november = InsightsWindow(InsightsPeriod.THIS_MONTH, YearMonth.of(2026, 11))
        assertEquals(LocalDate.of(2026, 11, 10)..LocalDate.of(2026, 12, 9), november.range(today, rule))
        assertEquals(LocalDate.of(2026, 10, 10)..LocalDate.of(2026, 11, 9), november.previous(today, rule))
    }

    @Test
    fun `an earlier month shows its own figures without this month's pace or payments due`() {
        val e = engine(
            listOf(
                tx(20261210, -90_000, "food"),
                tx(20261120, -30_000, "food", payee = "Market"),
                tx(20261015, -10_000, "food"),
            ),
            budget = listOf(budgetLine("food", "Groceries", 50_000, -90_000)),
            schedules = listOf(InsightSchedule("s", "Rent", "chq", null, -100_000, listOf(today.plusDays(1)))),
        )
        val november = InsightsWindow(InsightsPeriod.THIS_MONTH, YearMonth.of(2026, 11))
        val overview = e.overview(november)
        assertEquals(30_000L, overview.cashFlow.spentCents)
        assertEquals(10_000L, overview.previousCashFlow.spentCents)
        assertEquals(1_000L, overview.dailyAverageCents)
        assertEquals(YearMonth.of(2026, 11), overview.months.last().month)
        assertTrue(overview.pace.isEmpty())
        assertEquals(listOf(Insight.SpendingUp("Groceries", 20_000)), overview.insights)
        assertEquals(listOf("Market"), e.topPayees(november).map { it.name })
        assertEquals(30_000L, e.categoryTrend("food", last = YearMonth.of(2026, 11)).months.last().second)
        assertEquals(12, e.overview(InsightsWindow(InsightsPeriod.YEAR_TO_DATE, YearMonth.of(2025, 12))).months.size)
    }

    @Test
    fun `income breaks down by category and payee and leaves out spending and transfers`() {
        val salary = tx(20261201, 400_000, "pay", payee = "Employer")
        val bonus = tx(20261210, 50_000, "pay", payee = "Employer")
        val sale = tx(20261205, 30_000, payee = "Buyer")
        val e = engine(listOf(
            salary, bonus, sale,
            tx(20261211, -10_000, "pay", payee = "Employer"), // paid back
            tx(20261204, 2_000, "food", payee = "Market"), // a refund belongs to spending
            tx(20261205, 50_000, account = "card", transferTo = "chq"),
            tx(20261103, 300_000, "pay", payee = "Employer"),
        ))
        val window = InsightsWindow(InsightsPeriod.THIS_MONTH)
        val byCategory = e.income(window, InsightsGroupBy.CATEGORY)
        assertEquals(470_000L, byCategory.totalCents)
        assertEquals(e.cashFlow(window.range(today)).incomeCents, byCategory.totalCents)
        assertEquals(listOf("Salary" to 440_000L, "Uncategorized" to 30_000L), byCategory.slices.map { it.name to it.cents })
        assertTrue(byCategory.slices.first().transactionIds.containsAll(listOf(salary.id, bonus.id)))
        assertEquals(SliceChange("pay", "Salary", 440_000, 300_000), byCategory.changes.first())
        assertEquals(listOf("Employer" to 440_000L, "Buyer" to 30_000L),
            e.income(window, InsightsGroupBy.PAYEE).slices.map { it.name to it.cents })
        assertEquals(300_000L, e.income(window.shifted(-1, YearMonth.of(2026, 12)), InsightsGroupBy.CATEGORY).totalCents)
    }

    @Test
    fun `chosen categories narrow spending and payees but not balances`() {
        val data = InsightsData(
            listOf(
                tx(20261202, -5_000, "food", payee = "Market"),
                tx(20261203, -2_000, "dine", payee = "Cafe"),
                tx(20261204, -900),
            ),
            accounts, categories, emptyList(), emptyList(), today,
        )
        val engine = InsightsEngine(data, categoryIds = setOf("dine"))
        assertEquals(2_000, engine.spending(InsightsPeriod.THIS_MONTH, InsightsGroupBy.CATEGORY).totalCents)
        assertEquals(listOf("Cafe"), engine.topPayees(InsightsPeriod.THIS_MONTH).map { it.name })
        assertEquals(InsightsEngine(data).netWorth().totalCents, engine.netWorth().totalCents)
    }

    @Test
    fun `cash flow counts income and net spending but not transfers between budget accounts`() {
        val e = engine(listOf(
            tx(20261201, 400_000, "pay"),
            tx(20261203, -10_000, "food"),
            tx(20261204, 2_000, "food"), // refund
            tx(20261205, -50_000, transferTo = "card"), // card payment, inside scope
            tx(20261205, 50_000, account = "card", transferTo = "chq"),
            tx(20261206, -30_000, "rent", transferTo = "inv"), // categorized, leaves the budget
            tx(20261207, -20_000, transferTo = "inv"), // uncategorized move off budget
            tx(20261208, 5_000), // uncategorized money in
            tx(20261209, -1_000, "food", account = "inv"), // off budget, out of scope
            tx(20261201, 999_999, startingBalance = true),
            tx(20261120, -7_000, "food"), // previous month
        ))
        val flow = e.cashFlow(InsightsPeriod.THIS_MONTH.range(today))
        assertEquals(405_000L, flow.incomeCents)
        assertEquals(38_000L, flow.spentCents)
        assertEquals(367_000L, flow.netCents)
        assertEquals(367_000.0 / 405_000, flow.savingsRate!!, 1e-9)
        assertNull(CashFlow(0, 100).savingsRate)
    }

    @Test
    fun `overview compares daily spending with the previous period and lists six months`() {
        val o = engine(listOf(tx(20261210, -15_000, "food"), tx(20261110, -30_000, "food"))).overview(InsightsPeriod.THIS_MONTH)
        assertEquals(1_000L, o.dailyAverageCents)
        assertEquals(2_000L, o.previousDailyAverageCents)
        assertEquals((7..12).map { YearMonth.of(2026, it) }, o.months.map { it.month })
        assertEquals(15_000L, o.months.last().spentCents)
    }

    @Test
    fun `budget pace flags categories over or on pace to go over`() {
        val o = engine(
            listOf(
                tx(20261202, -6_000, "dine"), tx(20261206, -6_000, "dine"), tx(20261210, -6_800, "dine"),
                tx(20261203, -10_000, "food"), tx(20261208, -10_000, "food"), tx(20261212, -100, "food"),
                tx(20261201, -120_000, "rent"),
            ),
            budget = listOf(
                budgetLine("food", "Groceries", 60_000, -20_100),
                budgetLine("dine", "Dining", 20_000, -18_800),
                budgetLine("rent", "Housing", 100_000, -120_000),
                budgetLine("none", "Nothing budgeted", 0, -5_000),
            ),
        ).overview(InsightsPeriod.THIS_MONTH)
        assertEquals(listOf("Housing", "Dining", "Groceries"), o.pace.map { it.name })
        assertEquals(listOf(1, 3, 3), o.pace.map { it.transactions })
        assertTrue(Insight.Overspent("Housing", 20_000) in o.insights)
        // 18,800 in 15 days crosses 20,000 on day 16; 31 days project 38,853.
        assertTrue(Insight.OnPaceToOverspend("Dining", LocalDate.of(2026, 12, 16), 18_853) in o.insights)
        assertTrue(o.insights.none { it is Insight.OnPaceToOverspend && it.name == "Groceries" })
    }

    @Test
    fun `month outlook spreads what the everyday categories have left over the days to come`() {
        val outlook = engine(
            listOf(
                tx(20261202, -6_000, "dine"), tx(20261206, -6_000, "dine"), tx(20261210, -6_800, "dine"),
                // Spent from often last month, so it is an everyday category from the first of this one.
                tx(20261103, -9_000, "food"), tx(20261110, -9_000, "food"), tx(20261117, -9_000, "food"),
                tx(20261201, -120_000, "rent"),
            ),
            budget = listOf(
                budgetLine("food", "Groceries", 60_000, 0),
                budgetLine("dine", "Dining", 20_000, -18_800),
                budgetLine("rent", "Housing", 100_000, -120_000),
            ),
        ).monthOutlook()
        assertEquals(2, outlook.everydayCount)
        assertEquals(setOf("food", "dine"), outlook.everydayCategoryIds)
        assertEquals(61_200L, outlook.everydayLeftCents)
        assertEquals(17, outlook.daysLeft) // the 15th through the 31st
        assertEquals(3_600L, outlook.safePerDayCents)
        assertEquals(listOf("Housing" to null, "Dining" to LocalDate.of(2026, 12, 16)), outlook.warnings.map { it.line.name to it.runsOut })
        assertEquals(1, outlook.onTrackCount)
    }

    @Test
    fun `month outlook tells a used up category from one that is running out or overspent`() {
        val dining = listOf(tx(20261202, -6_000, "dine"), tx(20261206, -6_000, "dine"), tx(20261210, -6_000, "dine"))
        fun warning(budgeted: Long) =
            engine(dining, budget = listOf(budgetLine("dine", "Dining", budgeted, -18_000))).monthOutlook().warnings.single()
        assertEquals(true, warning(18_000).isUsedUp)
        assertEquals(false, warning(18_001).isUsedUp)
        assertEquals(false, warning(17_999).isUsedUp)
    }

    @Test
    fun `month outlook never offers overspent money`() {
        val dining = listOf(tx(20261202, -4_000, "dine"), tx(20261206, -4_000, "dine"), tx(20261210, -4_000, "dine"))
        val outlook = engine(dining, budget = listOf(budgetLine("dine", "Dining", 10_000, -12_000))).monthOutlook()
        assertEquals(0L, outlook.safePerDayCents)
        assertEquals(0, engine(emptyList()).monthOutlook().everydayCount)
    }

    @Test
    fun `a bill paid in full early is not on pace to go over`() {
        val o = engine(
            listOf(tx(20261201, -110_000, "rent"), tx(20261203, -2_500, "dine")),
            budget = listOf(
                budgetLine("rent", "Housing", 110_000, -110_000),
                budgetLine("dine", "Dining", 3_000, -2_500),
            ),
        ).overview(InsightsPeriod.THIS_MONTH)
        assertTrue(o.insights.none { it is Insight.OnPaceToOverspend || it is Insight.Overspent })
        assertTrue(o.pace.none { it.isEveryday })
    }

    @Test
    fun `budget pace counts money carried into the month`() {
        val dining = listOf(tx(20261202, -4_000, "dine"), tx(20261206, -4_000, "dine"), tx(20261210, -4_000, "dine"))

        // 500.00 carried in: spending past the month's 100.00 isn't overspending.
        val ahead = engine(dining, budget = listOf(budgetLine("dine", "Dining", 10_000, -12_000, carriedIn = 50_000)))
            .overview(InsightsPeriod.THIS_MONTH)
        assertEquals(listOf(false), ahead.pace.map { it.isOver })
        assertTrue(ahead.insights.none { it is Insight.OnPaceToOverspend || it is Insight.Overspent })

        // 90.00 overspent last month: within the month's 200.00, but the balance is 10.00 short.
        val behind = engine(dining, budget = listOf(budgetLine("dine", "Dining", 20_000, -12_000, carriedIn = -9_000)))
            .overview(InsightsPeriod.THIS_MONTH)
        assertEquals(listOf(true), behind.pace.map { it.isOver })
        assertTrue(Insight.Overspent("Dining", 1_000) in behind.insights)
    }

    @Test
    fun `schedules due this week are summed as money out`() {
        val o = engine(emptyList(), schedules = listOf(
            InsightSchedule("s1", "Phone", "chq", null, -4_197, listOf(today.plusDays(2))),
            InsightSchedule("s2", "Streaming", "card", null, -1_500, listOf(today.plusDays(6), today.plusDays(36))),
            InsightSchedule("s3", "Later", "chq", null, -9_000, listOf(today.plusDays(7))),
            InsightSchedule("s4", "Card payment", "chq", "card", -50_000, listOf(today.plusDays(1))),
        )).overview(InsightsPeriod.THIS_MONTH)
        assertTrue(Insight.SchedulesDue(2, 5_697) in o.insights)
    }

    @Test
    fun `spending groups by category, group, payee, tag and account with shares and changes`() {
        val e = engine(listOf(
            tx(20261202, -30_000, "rent", payee = "Landlord"),
            tx(20261203, -6_000, "food", payee = "Market", notes = "weekly #home"),
            tx(20261204, -4_000, "dine", payee = "Cafe", notes = "#work #home", account = "card"),
            tx(20261110, -1_000, "dine", payee = "Cafe"),
            tx(20261110, -20_000, "food", payee = "Market"),
        ))
        val byCategory = e.spending(InsightsPeriod.THIS_MONTH, InsightsGroupBy.CATEGORY)
        assertEquals(40_000L, byCategory.totalCents)
        assertEquals(listOf("Housing", "Groceries", "Dining"), byCategory.slices.map { it.name })
        assertEquals(0.75, byCategory.slices.first().share, 1e-9)
        assertEquals(listOf("Housing" to 30_000L, "Groceries" to -14_000L, "Dining" to 3_000L), byCategory.changes.map { it.name to it.deltaCents })

        assertEquals(listOf("Bills" to 30_000L, "Everyday" to 10_000L),
            e.spending(InsightsPeriod.THIS_MONTH, InsightsGroupBy.GROUP).slices.map { it.name to it.cents })
        assertEquals("Landlord", e.spending(InsightsPeriod.THIS_MONTH, InsightsGroupBy.PAYEE).slices.first().name)
        assertEquals(listOf("Untagged", "#home", "#home + #work"),
            e.spending(InsightsPeriod.THIS_MONTH, InsightsGroupBy.TAG).slices.map { it.name })
        assertEquals(listOf("Chequing" to 36_000L, "Credit card" to 4_000L),
            e.spending(InsightsPeriod.THIS_MONTH, InsightsGroupBy.ACCOUNT).slices.map { it.name to it.cents })
    }

    @Test
    fun `account filter narrows the scope`() {
        val e = engine(listOf(tx(20261203, -6_000, "food"), tx(20261204, -4_000, "dine", account = "card")), accountIds = setOf("card"))
        assertEquals(4_000L, e.cashFlow(InsightsPeriod.THIS_MONTH.range(today)).spentCents)
    }

    @Test
    fun `trend, heatmap and top payees`() {
        val e = engine(listOf(
            tx(20261201, -1_000, "food", payee = "Market"),
            tx(20261201, -2_000, "food", payee = "Market"),
            tx(20261205, -500, "dine", payee = "Cafe"),
            tx(20260105, -12_000, "food", payee = "Market"),
            tx(20251205, -99_000, "food"), // 13 months ago, outside the trend
        ))
        val trend = e.categoryTrend("food")
        assertEquals(12, trend.months.size)
        assertEquals(YearMonth.of(2026, 1) to 12_000L, trend.months.first())
        assertEquals(3_000L, trend.months.last().second)
        assertEquals(1_250L, trend.averageCents)
        assertEquals(listOf("food", "dine"), e.trendCategories().map { it.first })

        val days = e.heatmap(YearMonth.of(2026, 12))
        assertEquals(31, days.size)
        assertEquals(3_000L, days[0].cents)
        assertEquals(2, days[0].transactionIds.size)
        assertEquals(500L, days[4].cents)

        assertEquals(listOf("Market", "Cafe"), e.topPayees(InsightsPeriod.THIS_MONTH).map { it.name })
    }

    @Test
    fun `net worth walks back from today's balances`() {
        val e = engine(listOf(
            tx(20261210, 100_000, "pay"),
            tx(20261105, -50_000, "rent"),
            tx(20260920, 10_000, "pay", account = "inv"),
        ))
        val nw = e.netWorth()
        assertEquals(2_523_000L, nw.totalCents)
        assertEquals(2_523_000L, nw.months.last().second)
        assertEquals(2_423_000L, nw.months[10].second) // end of November
        assertEquals(2_473_000L, nw.months[9].second) // end of October
        // Since 15 September: +1,000.00, -500.00 and +100.00.
        assertEquals(60_000L, nw.quarterChangeCents)
        assertEquals(2_652_000L, nw.assetsCents)
        assertEquals(-129_000L, nw.debtsCents)
        assertEquals(listOf("Investments", "Chequing", "Credit card"), nw.accounts.map { it.name })
    }

    @Test
    fun `forecast adds scheduled occurrences to the end of the month`() {
        val f = engine(emptyList(), schedules = listOf(
            InsightSchedule("rent", "Rent", "chq", null, -100_000, listOf(today.plusDays(1))),
            InsightSchedule("pay", "Salary", "chq", null, 200_000, listOf(today.plusDays(10), today.plusDays(40))),
            InsightSchedule("move", "Card payment", "chq", "card", -50_000, listOf(today.plusDays(3))),
            InsightSchedule("save", "To investments", "chq", "inv", -10_000, listOf(today.plusDays(5))),
            InsightSchedule("past", "Missed", "chq", null, -1, listOf(today.minusDays(1))),
        )).forecast()
        assertEquals(LocalDate.of(2026, 12, 31), f.date)
        assertEquals(283_000L, f.startCents)
        assertEquals(373_000L, f.endCents)
        assertEquals(173_000L, f.lowCents)
        assertEquals(4, f.occurrences)
    }

    @Test
    fun `an occurrence already entered is not still to come`() {
        val next = today.plusMonths(1)
        val dates = listOf(today, next)
        // Entered on its own day.
        assertEquals(listOf(next), InsightSchedule.unpaidDates(dates, setOf(today), nextDate = today, nextDatePaid = true))
        // Paid a day early: Actual reads the next date as paid, and later occurrences still count.
        assertEquals(listOf(next), InsightSchedule.unpaidDates(dates, setOf(today.minusDays(1)), nextDate = today, nextDatePaid = true))
        // Last month's payment settles nothing here.
        assertEquals(dates, InsightSchedule.unpaidDates(dates, setOf(today.minusMonths(1)), nextDate = today, nextDatePaid = false))
    }

    @Test
    fun `the previous period is never empty and never overlaps this one`() {
        val holidays = setOf(LocalDate.of(2026, 12, 25))
        val rules = (1..31).flatMap { day -> StartDayAdjustment.entries.map { MonthStartRule(day, it, holidays = holidays) } }
        val days = generateSequence(LocalDate.of(2026, 12, 1)) { it.plusDays(1) }.takeWhile { it.year < 2029 }.toList()
        rules.forEach { rule ->
            days.forEach { day ->
                InsightsPeriod.entries.forEach { period ->
                    val previous = period.previous(day, rule)
                    assertTrue("$period on $day with $rule: $previous", !previous.isEmpty())
                    assertTrue("$period on $day with $rule: $previous", previous.endInclusive < period.range(day, rule).start)
                }
            }
        }
    }

    @Test
    fun `overview opens on a period's first day when last month's started later`() {
        // 25 December is a holiday, so this period starts on the 24th and the one before it on 25 November.
        val rule = MonthStartRule(25, StartDayAdjustment.PREVIOUS_WORKING_DAY, holidays = setOf(LocalDate.of(2026, 12, 25)))
        val firstDay = LocalDate.of(2026, 12, 24)
        val overview = InsightsEngine(
            InsightsData(listOf(tx(20261224, -4_000, "food"), tx(20261125, -3_000, "food")), accounts, categories, emptyList(), emptyList(), firstDay),
            monthStart = rule,
        ).overview(InsightsPeriod.THIS_MONTH)
        assertEquals(4_000L, overview.dailyAverageCents)
        assertEquals(3_000L, overview.previousDailyAverageCents)
    }

    @Test
    fun `a month start day moves periods, months, the calendar and the forecast`() {
        val rule = MonthStartRule(day = 10)
        val e = InsightsEngine(
            InsightsData(
                listOf(tx(20261208, -5_000, "food"), tx(20261210, -7_000, "food"), tx(20261112, -3_000, "food"), tx(20261105, -1_000, "food")),
                accounts, categories, emptyList(), emptyList(), today,
            ),
            monthStart = rule,
        )
        assertEquals(LocalDate.of(2026, 12, 10)..today, InsightsPeriod.THIS_MONTH.range(today, rule))
        assertEquals(LocalDate.of(2026, 11, 10)..LocalDate.of(2026, 11, 15), InsightsPeriod.THIS_MONTH.previous(today, rule))
        assertEquals(LocalDate.of(2026, 10, 10)..today, InsightsPeriod.LAST_3_MONTHS.range(today, rule))
        assertEquals(LocalDate.of(2026, 1, 10)..today, InsightsPeriod.YEAR_TO_DATE.range(today, rule))
        // Before the start day, the current month is still the one that began last month.
        assertEquals(LocalDate.of(2026, 11, 10)..LocalDate.of(2026, 12, 5), InsightsPeriod.THIS_MONTH.range(LocalDate.of(2026, 12, 5), rule))

        val months = e.monthFlows(2)
        assertEquals(listOf(YearMonth.of(2026, 11), YearMonth.of(2026, 12)), months.map { it.month })
        assertEquals(listOf(8_000L, 7_000L), months.map { it.spentCents })

        val days = e.heatmap(e.currentMonth)
        assertEquals(LocalDate.of(2026, 12, 10), days.first().date)
        assertEquals(LocalDate.of(2027, 1, 9), days.last().date)
        assertEquals(7_000L, days.sumOf { it.cents })

        assertEquals(LocalDate.of(2027, 1, 9), e.forecast().date)
        assertEquals(listOf(8_000L, 7_000L), e.categoryTrend("food", 2).months.map { it.second })
    }

    @Test
    fun `the calendar totals a day's income and spending with every transaction behind them`() {
        val e = engine(listOf(tx(20261210, -4_000, "food"), tx(20261210, -1_000, "dine"), tx(20261210, 90_000, "pay"), tx(20261211, -2_000, "food")))
        val day = e.heatmap(YearMonth.of(2026, 12)).first { it.date == LocalDate.of(2026, 12, 10) }
        assertEquals(5_000L, day.cents)
        assertEquals(90_000L, day.incomeCents)
        assertEquals(3, day.allTransactionIds.size)
    }

    @Test
    fun `net worth groups follow account groups, or on and off budget without any`() {
        val plain = engine(emptyList()).netWorth(accountIds = null).grouped()
        assertEquals(listOf("on-budget", "off-budget"), plain.map { it.key })
        assertEquals(412_000L - 129_000L, plain.first().totalCents)
        assertEquals(2_240_000L, plain.last().totalCents)

        val grouped = accounts.map {
            when (it.id) {
                "chq" -> it.copy(groupId = "cash", groupName = "Cash")
                "card" -> it.copy(groupId = "cash", groupName = "Cash")
                else -> it
            }
        }
        val e = InsightsEngine(InsightsData(emptyList(), grouped, categories, emptyList(), emptyList(), today), accountIds = setOf("chq", "card", "inv"))
        val groups = e.netWorth(accountIds = setOf("chq", "card", "inv")).grouped()
        assertEquals(listOf("group:cash", "other"), groups.map { it.key })
        assertEquals("Cash", groups.first().name)
        assertEquals(283_000L, groups.first().totalCents)
        assertEquals(2_240_000L, groups.last().totalCents)
    }
}
