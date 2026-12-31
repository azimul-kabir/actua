package com.azimulkabir.actua.data.insights

import com.azimulkabir.actua.data.budget.model.ActualTransaction
import com.azimulkabir.actua.data.home.MonthStartRule
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YearInMoneyTest {
    private val categories = listOf(
        InsightCategory("food", "Groceries", "g1", "Everyday", false),
        InsightCategory("rent", "Housing", "g2", "Bills", false),
        InsightCategory("pay", "Salary", "inc", "Income", true),
    ).associateBy { it.id }
    private var nextId = 0

    private fun tx(
        date: Int, cents: Long, category: String?, account: String = "chq", payee: String? = null, parent: String? = null,
        startingBalance: Boolean = false,
    ) = ActualTransaction(
        id = "t${nextId++}", accountId = account, date = date, amountCents = cents,
        payeeId = payee, payeeName = payee, categoryId = category, categoryName = categories[category]?.name,
        notes = null, cleared = true, reconciled = false, transferId = null, isParent = false, parentId = parent,
        tombstone = false, sortOrder = null, importedPayee = null, scheduleId = null, transferAccountId = null,
        startingBalance = startingBalance, categoryIsIncome = category?.let { categories[it]?.isIncome },
    )

    /** Accounts whose balances are what [transactions] add up to. */
    private fun data(today: LocalDate, transactions: List<ActualTransaction>) = InsightsData(
        transactions,
        listOf("chq" to false, "loan" to true).map { (id, offBudget) ->
            InsightAccount(id, id, offBudget, closed = false, balanceCents = transactions.filter { it.accountId == id }.sumOf { it.amountCents })
        },
        categories, emptyList(), emptyList(), today,
    )

    /** Salary, rent and one grocery trip in each month, groceries growing by a dollar a month. */
    private fun year(year: Int, months: IntRange = 1..12, income: Boolean = true): List<ActualTransaction> = months.flatMap { month ->
        val base = year * 10_000 + month * 100
        listOfNotNull(
            tx(base + 1, 300_000, "pay").takeIf { income },
            tx(base + 2, -100_000, "rent", payee = "Landlord"),
            tx(base + 3, -20_000L - month * 100, "food", payee = "Corner shop"),
        )
    }

    private inline fun <reified T : YearCard> YearStory.card(): T? = cards.filterIsInstance<T>().singleOrNull()

    @Test fun `every figure matches Insights for the same year`() {
        val today = LocalDate.of(2027, 1, 10)
        val data = data(today, year(2025) + year(2026) + tx(20260703, -5_000, "food", payee = "Corner shop"))
        for (monthStart in listOf(MonthStartRule.CALENDAR_MONTH, MonthStartRule(3))) {
            val story = YearInMoney.story(data, 2026, monthStart = monthStart)!!
            val engine = InsightsEngine(data, monthStart = monthStart)
            val window = InsightsWindow(InsightsPeriod.YEAR_TO_DATE, YearMonth.of(2026, 12))
            val overview = engine.overview(window)
            val spending = engine.spending(window, InsightsGroupBy.CATEGORY)
            assertEquals(
                YearCard.Flow(overview.cashFlow.incomeCents, overview.cashFlow.spentCents, overview.cashFlow.savingsRate),
                story.card<YearCard.Flow>(),
            )
            assertEquals(YearCard.Categories(spending.slices.take(3), spending.changes.first()), story.card<YearCard.Categories>())
            assertEquals(overview.months.minBy { it.spentCents }.spentCents, story.card<YearCard.QuietMonth>()!!.cents)
            val worth = engine.netWorth(count = 14).months.toMap()
            assertEquals(
                YearCard.Worth(worth.getValue(YearMonth.of(2025, 12)), worth.getValue(YearMonth.of(2026, 12))),
                story.card<YearCard.Worth>(),
            )
            assertFalse(story.inProgress)
        }
    }

    @Test fun `a first year has no comparison and no net worth`() {
        val story = YearInMoney.story(data(LocalDate.of(2026, 12, 28), year(2026, 6..12)), 2026)!!
        assertNull(story.card<YearCard.Categories>()!!.changed)
        assertNull(story.card<YearCard.Worth>())
        assertTrue(story.inProgress)
        // December isn't over, so June is the quietest whole month.
        assertEquals(YearMonth.of(2026, 6), story.card<YearCard.QuietMonth>()!!.month)
    }

    @Test fun `a year needs three months of data and months without any are skipped`() {
        val today = LocalDate.of(2027, 1, 10)
        assertNull(YearInMoney.story(data(today, year(2026, 11..12)), 2026))
        assertNull(YearInMoney.story(data(today, year(2026)), 2028))
        val gaps = YearInMoney.story(data(today, year(2026, 2..3) + year(2026, 9..9)), 2026)!!
        assertEquals(YearCard.QuietMonth(YearMonth.of(2026, 2), 120_200), gaps.card<YearCard.QuietMonth>())
    }

    @Test fun `a year without income has no savings rate`() {
        val flow = YearInMoney.story(data(LocalDate.of(2027, 1, 10), year(2026, income = false)), 2026)!!.card<YearCard.Flow>()!!
        assertEquals(0L, flow.incomeCents)
        assertNull(flow.savingsRate)
    }

    @Test fun `a leap day belongs to its year`() {
        val today = LocalDate.of(2029, 1, 10)
        val without = YearInMoney.story(data(today, year(2028)), 2028)!!
        val with = YearInMoney.story(data(today, year(2028) + tx(20280229, -700, "food")), 2028)!!
        assertEquals(without.card<YearCard.Flow>()!!.spentCents + 700, with.card<YearCard.Flow>()!!.spentCents)
        assertEquals(without.card<YearCard.Glance>()!!.transactions + 1, with.card<YearCard.Glance>()!!.transactions)
    }

    @Test fun `visits count purchases, not refunds or split lines`() {
        val extra = listOf(
            tx(20260504, -300, "food", payee = "Cafe", parent = "split"), tx(20260504, -200, "rent", payee = "Cafe", parent = "split"),
            tx(20260505, 100, "food", payee = "Cafe"),
        )
        val story = YearInMoney.story(data(LocalDate.of(2027, 1, 10), year(2026, 1..4) + extra), 2026)!!
        // Landlord and Corner shop have four each; the larger total wins.
        assertEquals(YearCard.FavoritePayee("Landlord", 4, 400_000), story.card<YearCard.FavoritePayee>())
        assertEquals(4 * 3 + 2, story.card<YearCard.Glance>()!!.transactions)
    }

    @Test fun `wins count new goals, cleared debts and finished months`() {
        val loan = listOf(
            tx(20250110, -50_000, null, account = "loan", startingBalance = true), tx(20260610, 50_000, null, account = "loan"),
        )
        fun month(year: Int, month: Int, overspent: Boolean = false, vararg goals: String) =
            YearBudgetMonth(YearMonth.of(year, month), budgeted = true, overspent = overspent, goalsMet = goals.toSet())
        val budget = listOf(
            month(2025, 12, false, "car"), month(2026, 1, false, "car"), month(2026, 2, true, "car", "trip"),
            month(2026, 3, false, "trip"), month(2026, 12),
        )
        val story = YearInMoney.story(data(LocalDate.of(2026, 12, 28), year(2026) + loan), 2026, budget)!!
        // The car goal was already met, and December isn't over.
        assertEquals(YearCard.Wins(goalsReached = 1, debtsPaidOff = 1, monthsWithinBudget = 2), story.card<YearCard.Wins>())
        assertEquals(4, story.card<YearCard.Glance>()!!.monthsBudgeted)
        assertNull(YearInMoney.story(data(LocalDate.of(2027, 1, 10), year(2026)), 2026)!!.card<YearCard.Wins>())
    }

    @Test fun `Home offers the story from late December to the end of January`() {
        assertNull(YearInMoney.homeYear(LocalDate.of(2026, 12, 19)))
        assertEquals(2026, YearInMoney.homeYear(LocalDate.of(2026, 12, 20)))
        assertEquals(2026, YearInMoney.homeYear(LocalDate.of(2027, 1, 31)))
        assertNull(YearInMoney.homeYear(LocalDate.of(2027, 2, 1)))
    }
}
