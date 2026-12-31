package com.azimulkabir.actua.data.insights

import com.azimulkabir.actua.data.home.MonthStartRule
import com.azimulkabir.actua.data.insights.InsightsEngine.Companion.ymd
import java.time.LocalDate
import java.time.YearMonth

/** What Your year in money needs from one month of the budget. */
data class YearBudgetMonth(
    val month: YearMonth,
    /** Money was given to at least one category. */
    val budgeted: Boolean,
    /** At least one visible category ended below zero. */
    val overspent: Boolean,
    /** Categories holding at least their savings goal's amount. */
    val goalsMet: Set<String> = emptySet(),
)

/** One card of the story. Amounts are integer cents, and spending is positive. */
sealed interface YearCard {
    data class Glance(val transactions: Int, val monthsBudgeted: Int) : YearCard
    data class Flow(val incomeCents: Long, val spentCents: Long, val savingsRate: Double?) : YearCard

    /** The largest [top] categories, and the one that [changed] most from last year when there is a last year. */
    data class Categories(val top: List<SpendingSlice>, val changed: SliceChange?) : YearCard
    data class FavoritePayee(val name: String, val visits: Int, val cents: Long) : YearCard
    data class QuietMonth(val month: YearMonth, val cents: Long) : YearCard
    data class Worth(val startCents: Long, val endCents: Long) : YearCard
    data class Wins(val goalsReached: Int, val debtsPaidOff: Int, val monthsWithinBudget: Int) : YearCard
}

/** [inProgress] is true while the year isn’t over, so its figures run up to today. */
data class YearStory(val year: Int, val cards: List<YearCard>, val inProgress: Boolean = false)

/**
 * Your year in money: a few cards about one year, worked out with [InsightsEngine] over the same period the
 * Insights tabs show for that year, so every figure matches them. A card without enough data is left out.
 */
object YearInMoney {
    const val MIN_MONTHS = 3
    private const val TOP_CATEGORIES = 3
    private const val MIN_VISITS = 3
    private const val HOME_FIRST_DAY = 20

    /** The year Home offers its story for on [today]: from late December to the end of January, else null. */
    fun homeYear(today: LocalDate): Int? = when {
        today.monthValue == 12 && today.dayOfMonth >= HOME_FIRST_DAY -> today.year
        today.monthValue == 1 -> today.year - 1
        else -> null
    }

    private fun window(engine: InsightsEngine, year: Int) =
        InsightsWindow.ending(InsightsPeriod.YEAR_TO_DATE, YearMonth.of(year, 12), engine.currentMonth)

    /** The months of [year] up to now with any income or spending. */
    private fun activeMonths(engine: InsightsEngine, year: Int): List<MonthFlow> {
        val last = minOf(YearMonth.of(year, 12), engine.currentMonth)
        if (last.year < year) return emptyList()
        return engine.monthFlows(last.monthValue, last).filter { it.incomeCents != 0L || it.spentCents != 0L }
    }

    fun hasEnough(engine: InsightsEngine, year: Int): Boolean = activeMonths(engine, year).size >= MIN_MONTHS

    /**
     * The story of [year], or null with less than [MIN_MONTHS] months of data. [budget] holds the year's budget
     * months, and the December before them so a goal already met then isn't counted again.
     */
    fun story(
        data: InsightsData,
        year: Int,
        budget: List<YearBudgetMonth> = emptyList(),
        monthStart: MonthStartRule = MonthStartRule.CALENDAR_MONTH,
    ): YearStory? {
        val engine = InsightsEngine(data, monthStart = monthStart)
        val active = activeMonths(engine, year)
        if (active.size < MIN_MONTHS) return null
        val window = window(engine, year)
        val range = window.range(data.today, monthStart)
        val flow = engine.cashFlow(range)
        val cards = listOfNotNull(
            glance(data, range, budget.filter { it.month.year == year }),
            YearCard.Flow(flow.incomeCents, flow.spentCents, flow.savingsRate),
            categories(engine, window, year),
            favoritePayee(data, engine, range),
            quietMonth(engine, active),
            worth(data, engine, range, year),
            wins(data, range, budget, year),
        )
        return YearStory(year, cards, window.isCurrent)
    }

    private fun glance(data: InsightsData, range: ClosedRange<LocalDate>, budget: List<YearBudgetMonth>): YearCard {
        val days = range.start.ymd()..range.endInclusive.ymd()
        // A split counts once, and so do the two sides of a transfer.
        val recorded = data.transactions.asSequence()
            .filter { !it.tombstone && !it.startingBalance && it.date in days }
            .map { t -> t.parentId ?: t.transferId?.let { minOf(it, t.id) } ?: t.id }
            .toSet().size
        return YearCard.Glance(recorded, budget.count { it.budgeted })
    }

    private fun categories(engine: InsightsEngine, window: InsightsWindow, year: Int): YearCard? {
        val spending = engine.spending(window, InsightsGroupBy.CATEGORY)
        if (spending.slices.isEmpty()) return null
        return YearCard.Categories(
            spending.slices.take(TOP_CATEGORIES),
            spending.changes.firstOrNull().takeIf { hasEnough(engine, year - 1) },
        )
    }

    private fun favoritePayee(data: InsightsData, engine: InsightsEngine, range: ClosedRange<LocalDate>): YearCard? {
        val byId = data.transactions.associateBy { it.id }
        return engine.topPayees(range, Int.MAX_VALUE)
            .filter { it.key != InsightsEngine.NO_PAYEE }
            .map { payee ->
                // Refunds aren't visits, and the lines of one split are a single one.
                val visits = payee.transactionIds.mapNotNull(byId::get).filter { it.amountCents < 0 }
                    .distinctBy { it.parentId ?: it.id }.size
                YearCard.FavoritePayee(payee.name, visits, payee.cents)
            }
            .filter { it.visits >= MIN_VISITS }
            .maxWithOrNull(compareBy({ it.visits }, { it.cents }))
    }

    /** Only whole months with spending are compared: the month under way and unrecorded ones would always win. */
    private fun quietMonth(engine: InsightsEngine, active: List<MonthFlow>): YearCard? {
        val whole = active.filter { it.month < engine.currentMonth && it.spentCents > 0 }
        if (whole.size < MIN_MONTHS) return null
        return whole.minBy { it.spentCents }.let { YearCard.QuietMonth(it.month, it.spentCents) }
    }

    /** Left out in the first year, which has no worth to start from. */
    private fun worth(data: InsightsData, engine: InsightsEngine, range: ClosedRange<LocalDate>, year: Int): YearCard? {
        val start = range.start.ymd()
        if (data.transactions.none { !it.tombstone && it.date < start }) return null
        val before = YearMonth.of(year - 1, 12)
        val months = engine.netWorth(count = (engine.currentMonth.year - before.year) * 12 + engine.currentMonth.monthValue - 12 + 1)
            .months.toMap()
        val from = months[before] ?: return null
        val to = months[minOf(YearMonth.of(year, 12), engine.currentMonth)] ?: return null
        return YearCard.Worth(from, to)
    }

    private fun wins(data: InsightsData, range: ClosedRange<LocalDate>, budget: List<YearBudgetMonth>, year: Int): YearCard? {
        val months = budget.sortedBy { it.month }
        val metBefore = months.lastOrNull { it.month.year < year }?.goalsMet.orEmpty()
        val goals = months.filter { it.month.year == year }.flatMapTo(mutableSetOf()) { it.goalsMet } - metBefore
        val currentBudgetMonth = data.budgetMonths.monthOf(data.today)
        val within = months.count { it.month.year == year && it.month < currentBudgetMonth && it.budgeted && !it.overspent }
        val wins = YearCard.Wins(goals.size, debtsPaidOff(data, range), within)
        return wins.takeIf { it.goalsReached + it.debtsPaidOff + it.monthsWithinBudget > 0 }
    }

    /** Accounts that owed money when the year began and no longer did when it ended. */
    private fun debtsPaidOff(data: InsightsData, range: ClosedRange<LocalDate>): Int {
        val rows = data.transactions.filter { !it.tombstone && !it.isParent }.groupBy { it.accountId }
        val start = range.start.ymd()
        val end = range.endInclusive.ymd()
        return data.accounts.count { account ->
            val own = rows[account.id].orEmpty()
            val atEnd = account.balanceCents - own.filter { it.date > end }.sumOf { it.amountCents }
            val atStart = account.balanceCents - own.filter { it.date >= start }.sumOf { it.amountCents }
            atStart < 0 && atEnd >= 0
        }
    }
}
