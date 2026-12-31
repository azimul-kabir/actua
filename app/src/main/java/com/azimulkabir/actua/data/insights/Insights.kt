package com.azimulkabir.actua.data.insights

import com.azimulkabir.actua.data.budget.BudgetMonths
import com.azimulkabir.actua.data.budget.model.ActualTransaction
import com.azimulkabir.actua.data.home.HomeSummaryPeriod
import com.azimulkabir.actua.data.home.MonthStartRule
import com.azimulkabir.actua.data.reports.TagBucketing
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Insights: fixed report views computed on this device from data that already syncs (transactions,
 * budgets, accounts and schedules). Nothing here reads or writes Actual's dashboard tables.
 *
 * Amounts are integer cents. "Spent" is spending net of refunds in expense categories; "income" is
 * money in income categories plus uncategorized money in. A transfer counts only when it leaves the
 * accounts in scope with a category (for example a categorized payment into an off-budget account).
 */
enum class InsightsPeriod(val months: Int) {
    THIS_MONTH(1), LAST_3_MONTHS(3), YEAR_TO_DATE(12);

    /**
     * The period up to and including [today]. Months follow [monthStart]: a month is the pay period
     * that begins on its start day, so "this month" runs from the current period's start.
     */
    fun range(today: LocalDate, monthStart: MonthStartRule = MonthStartRule.CALENDAR_MONTH): ClosedRange<LocalDate> {
        val anchor = HomeSummaryPeriod.containing(today, monthStart).anchorMonth(monthStart)
        val first = when (this) {
            THIS_MONTH -> anchor
            LAST_3_MONTHS -> anchor.minusMonths(2)
            YEAR_TO_DATE -> YearMonth.of(anchor.year, 1)
        }
        return monthStart.startFor(first)..today
    }

    /** The same span one period earlier: last month to the same day, the 3 months before, or last year to date. */
    fun previous(today: LocalDate, monthStart: MonthStartRule = MonthStartRule.CALENDAR_MONTH): ClosedRange<LocalDate> {
        val current = range(today, monthStart)
        val shift = months.toLong()
        val anchor = HomeSummaryPeriod.containing(current.start, monthStart).anchorMonth(monthStart)
        val start = monthStart.startFor(anchor.minusMonths(shift))
        // Start days differ between months (short months, working days), so the same day of the month can
        // fall before that period starts or after it ends.
        val end = minOf(current.endInclusive.minusMonths(shift), current.start.minusDays(1))
        return start..maxOf(start, end)
    }
}

/**
 * The period Insights shows: [period] up to today, or, with [month], the whole of an earlier one. [month] is
 * the last month it covers, so an earlier year ends in December.
 */
data class InsightsWindow(val period: InsightsPeriod, val month: YearMonth? = null) {
    val isCurrent: Boolean get() = month == null

    /** The first and last month covered; [current] is the month today falls in. */
    fun months(current: YearMonth): ClosedRange<YearMonth> {
        val last = month ?: current
        val first = when (period) {
            InsightsPeriod.THIS_MONTH -> last
            InsightsPeriod.LAST_3_MONTHS -> last.minusMonths(2)
            InsightsPeriod.YEAR_TO_DATE -> YearMonth.of(last.year, 1)
        }
        return first..last
    }

    /** One period back ([delta] -1) or forward (+1); never later than the current one. */
    fun shifted(delta: Int, current: YearMonth): InsightsWindow =
        ending(period, (month ?: current).plusMonths(delta.toLong() * period.months), current)

    fun range(today: LocalDate, monthStart: MonthStartRule = MonthStartRule.CALENDAR_MONTH): ClosedRange<LocalDate> {
        if (month == null) return period.range(today, monthStart)
        return monthStart.startFor(months(month).start)..monthStart.startFor(month.plusMonths(1)).minusDays(1)
    }

    /** What the period compares with: a whole period with the whole one before it. */
    fun previous(today: LocalDate, monthStart: MonthStartRule = MonthStartRule.CALENDAR_MONTH): ClosedRange<LocalDate> {
        if (month == null) return period.previous(today, monthStart)
        val first = months(month).start
        return monthStart.startFor(first.minusMonths(period.months.toLong()))..monthStart.startFor(first).minusDays(1)
    }

    companion object {
        /** The [period] with [month] in it as its last month, or the current one when that isn't over yet. */
        fun ending(period: InsightsPeriod, month: YearMonth, current: YearMonth): InsightsWindow {
            val last = if (period == InsightsPeriod.YEAR_TO_DATE) YearMonth.of(month.year, 12) else month
            return InsightsWindow(period, last.takeIf { it < current })
        }
    }
}

enum class InsightsGroupBy { CATEGORY, GROUP, PAYEE, TAG, ACCOUNT }

data class InsightAccount(
    val id: String,
    val name: String,
    val offBudget: Boolean,
    val closed: Boolean,
    val balanceCents: Long,
    val groupId: String? = null,
    val groupName: String? = null,
)

data class InsightCategory(val id: String, val name: String, val groupId: String, val groupName: String, val isIncome: Boolean)

/**
 * One expense category's month from the budget: amounts as the budget stores them (spent is negative).
 * [availableCents] is the category's balance, with what was carried into the month.
 */
data class InsightBudgetLine(
    val categoryId: String,
    val name: String,
    val budgetedCents: Long,
    val spentCents: Long,
    val availableCents: Long,
)

/** A schedule's occurrences still to come, already resolved to dates. */
data class InsightSchedule(
    val id: String,
    val name: String,
    val accountId: String?,
    val transferAccountId: String?,
    val amountCents: Long,
    val dates: List<LocalDate>,
) {
    companion object {
        /**
         * The [dates] still to come. An occurrence that is already entered is in the balances, so it is left
         * out: one with a linked transaction on its own day ([paymentDates]), and the schedule's [nextDate]
         * when Actual reads it as paid ([nextDatePaid]), which includes a payment made a little early.
         */
        fun unpaidDates(
            dates: List<LocalDate>,
            paymentDates: Set<LocalDate>,
            nextDate: LocalDate?,
            nextDatePaid: Boolean,
        ): List<LocalDate> = dates.filterNot { it in paymentDates || (nextDatePaid && it == nextDate) }
    }
}

data class InsightsData(
    val transactions: List<ActualTransaction>,
    val accounts: List<InsightAccount>,
    val categories: Map<String, InsightCategory>,
    val budget: List<InsightBudgetLine>,
    val schedules: List<InsightSchedule>,
    val today: LocalDate,
    /** The days the month of [budget] covers. */
    val budgetMonths: BudgetMonths = BudgetMonths.CALENDAR,
) {
    companion object {
        val EMPTY = InsightsData(emptyList(), emptyList(), emptyMap(), emptyList(), emptyList(), LocalDate.MIN)
    }
}

data class MonthFlow(val month: YearMonth, val incomeCents: Long, val spentCents: Long) {
    val netCents get() = incomeCents - spentCents
}

data class CashFlow(val incomeCents: Long, val spentCents: Long) {
    val netCents get() = incomeCents - spentCents

    /** Share of income kept, or null without income. */
    val savingsRate: Double? get() = if (incomeCents > 0) netCents.toDouble() / incomeCents else null
}

/**
 * One budgeted category's month. [transactions] counts this month's spending in it: a category with a
 * few lump payments (rent, a loan) is a bill, so its pace isn't projected from the month's rate.
 */
data class PaceLine(
    val categoryId: String,
    val name: String,
    val spentCents: Long,
    val budgetedCents: Long,
    val availableCents: Long,
    val transactions: Int = 0,
) {
    val ratio: Double get() = if (budgetedCents > 0) spentCents.toDouble() / budgetedCents else 0.0

    /** What there was to spend this month, with money carried in, so being over agrees with the Budget tab. */
    val fundsCents: Long get() = spentCents + availableCents
    val isOver: Boolean get() = availableCents < 0
    val isEveryday: Boolean get() = transactions >= EVERYDAY_TRANSACTIONS

    companion object {
        const val EVERYDAY_TRANSACTIONS = 3
    }
}

/** A category that is overspent, or whose money is on pace to run out on [runsOut]. */
data class CategoryWarning(val line: PaceLine, val runsOut: LocalDate?) {
    /** The money is gone to the cent: not overspent, but nothing is left to run out later. */
    val isUsedUp: Boolean get() = !line.isOver && line.availableCents <= 0
}

/**
 * The rest of the budget's calendar month, for Home. [everydayLeftCents] is what is left in the [everydayCount]
 * categories the user spends from regularly, never negative. Bills have categories of their own, so the money
 * set aside for them isn't in it.
 */
data class MonthOutlook(
    val everydayLeftCents: Long,
    val everydayCount: Int,
    val dayOfMonth: Int,
    val daysInMonth: Int,
    val warnings: List<CategoryWarning>,
    /** Budgeted categories without a warning. */
    val onTrackCount: Int,
    /** The categories counted in [everydayLeftCents]. */
    val everydayCategoryIds: Set<String> = emptySet(),
) {
    /** The days still to come, today included. */
    val daysLeft: Int get() = daysInMonth - dayOfMonth + 1
    val safePerDayCents: Long get() = everydayLeftCents / daysLeft
}

sealed interface Insight {
    /** At this month's rate the category's money runs out on [date], [overCents] short by month end. */
    data class OnPaceToOverspend(val name: String, val date: LocalDate, val overCents: Long) : Insight
    data class Overspent(val name: String, val overCents: Long) : Insight
    /** Schedules due in the next 7 days and the money they move out (positive). */
    data class SchedulesDue(val count: Int, val outCents: Long) : Insight
    /** Spending is up the most in [name] against the previous period. */
    data class SpendingUp(val name: String, val deltaCents: Long) : Insight
}

data class InsightsOverview(
    val cashFlow: CashFlow,
    val previousCashFlow: CashFlow,
    val months: List<MonthFlow>,
    val dailyAverageCents: Long,
    val previousDailyAverageCents: Long,
    val dayOfMonth: Int,
    val daysInMonth: Int,
    val pace: List<PaceLine>,
    val insights: List<Insight>,
)

data class SpendingSlice(
    val key: String,
    val name: String,
    val cents: Long,
    val share: Double,
    val transactionIds: List<String>,
)

data class SliceChange(val key: String, val name: String, val currentCents: Long, val previousCents: Long) {
    val deltaCents get() = currentCents - previousCents
}

data class SpendingBreakdown(val totalCents: Long, val slices: List<SpendingSlice>, val changes: List<SliceChange>)

data class CategoryTrend(
    val categoryId: String?,
    val name: String,
    val months: List<Pair<YearMonth, Long>>,
) {
    val averageCents: Long get() = if (months.isEmpty()) 0 else months.sumOf { it.second } / months.size
}

/** One day's spending, with the day's income and the ids of every transaction behind both. */
data class DaySpend(
    val date: LocalDate,
    val cents: Long,
    val transactionIds: List<String>,
    val incomeCents: Long = 0,
    val incomeTransactionIds: List<String> = emptyList(),
) {
    /** Every transaction counted that day, spending and income. */
    val allTransactionIds: List<String> get() = transactionIds + incomeTransactionIds
}

data class AccountBalance(
    val id: String,
    val name: String,
    val cents: Long,
    val offBudget: Boolean,
    val groupId: String? = null,
    val groupName: String? = null,
)

/**
 * Net worth accounts folded together. [key] is [KEY_ON_BUDGET], [KEY_OFF_BUDGET] or [KEY_OTHER] (named
 * by the screen, so [name] is null), or `group:<id>` with the account group's [name].
 */
data class NetWorthGroup(val key: String, val name: String?, val totalCents: Long, val accounts: List<AccountBalance>) {
    companion object {
        const val KEY_ON_BUDGET = "on-budget"
        const val KEY_OFF_BUDGET = "off-budget"
        const val KEY_OTHER = "other"
    }
}

data class NetWorth(
    val totalCents: Long,
    val quarterChangeCents: Long,
    val months: List<Pair<YearMonth, Long>>,
    val assetsCents: Long,
    val debtsCents: Long,
    val accounts: List<AccountBalance>,
) {
    /**
     * The accounts in the groups the Accounts tab uses, largest total first, with any account that has no
     * group last under "other"; or on and off budget when no account is in a group. A group's total is
     * what its accounts add up to, so debts count against it.
     */
    fun grouped(): List<NetWorthGroup> {
        if (accounts.none { it.groupId != null }) {
            return listOf(
                NetWorthGroup.KEY_ON_BUDGET to accounts.filter { !it.offBudget },
                NetWorthGroup.KEY_OFF_BUDGET to accounts.filter { it.offBudget },
            ).filter { it.second.isNotEmpty() }.map { (key, rows) -> NetWorthGroup(key, null, rows.sumOf { it.cents }, rows) }
        }
        val named = accounts.filter { it.groupId != null }.groupBy { it.groupId!! }.map { (id, rows) ->
            NetWorthGroup("group:$id", rows.first().groupName.orEmpty(), rows.sumOf { it.cents }, rows)
        }.sortedByDescending { it.totalCents }
        val rest = accounts.filter { it.groupId == null }
        return if (rest.isEmpty()) named else named + NetWorthGroup(NetWorthGroup.KEY_OTHER, null, rest.sumOf { it.cents }, rest)
    }
}

data class Forecast(val date: LocalDate, val startCents: Long, val endCents: Long, val lowCents: Long, val occurrences: Int)

/**
 * [monthStart] sets where each month begins for periods, the monthly charts, the spending calendar, net
 * worth history and the month-end forecast. Budget pace stays on the budget's own month.
 * [categoryIds] narrows income and spending to those categories; balances and budget pace ignore it.
 */
class InsightsEngine(
    private val data: InsightsData,
    accountIds: Set<String>? = null,
    private val monthStart: MonthStartRule = MonthStartRule.CALENDAR_MONTH,
    categoryIds: Set<String>? = null,
) {
    private val today = data.today

    /** The budget month under way, and how far into it [today] is. */
    private val budgetMonth = data.budgetMonths.monthOf(today)
    private val budgetPeriod = data.budgetMonths.periodOf(budgetMonth)
    private val budgetDay = (ChronoUnit.DAYS.between(budgetPeriod.start, today) + 1).toInt()
    private val onlyCategories = categoryIds?.takeIf { it.isNotEmpty() }

    /** The month, by the pay period that [today] falls in. */
    val currentMonth: YearMonth = HomeSummaryPeriod.containing(today, monthStart).anchorMonth(monthStart)

    /** The days of [month], from its start day to the day before the next month's. */
    fun monthRange(month: YearMonth): ClosedRange<LocalDate> =
        monthStart.startFor(month)..monthStart.startFor(month.plusMonths(1)).minusDays(1)
    private val accountsById = data.accounts.associateBy { it.id }

    /** Accounts in scope: the chosen ones, or every on-budget account. */
    val scope: Set<String> = accountIds?.takeIf { it.isNotEmpty() }
        ?: data.accounts.filter { !it.offBudget }.map { it.id }.toSet()

    private enum class Kind { INCOME, EXPENSE }

    private fun kind(t: ActualTransaction): Kind? = when {
        t.startingBalance || t.tombstone || t.isParent -> null
        t.accountId !in scope -> null
        onlyCategories != null && t.categoryId !in onlyCategories -> null
        t.transferAccountId != null && (t.categoryId == null || t.transferAccountId in scope) -> null
        t.categoryIsIncome == true || data.categories[t.categoryId]?.isIncome == true -> Kind.INCOME
        t.categoryId == null && t.amountCents > 0 -> Kind.INCOME
        else -> Kind.EXPENSE
    }

    private val classified: List<Pair<ActualTransaction, Kind>> =
        data.transactions.mapNotNull { t -> kind(t)?.let { t to it } }

    private fun ClosedRange<LocalDate>.ymd() = start.ymd()..endInclusive.ymd()

    private fun rows(range: ClosedRange<LocalDate>): List<Pair<ActualTransaction, Kind>> {
        val ymd = range.ymd()
        return classified.filter { it.first.date in ymd }
    }

    fun cashFlow(range: ClosedRange<LocalDate>): CashFlow {
        var income = 0L
        var spent = 0L
        rows(range).forEach { (t, kind) ->
            if (kind == Kind.INCOME) income += t.amountCents else spent -= t.amountCents
        }
        return CashFlow(income, spent)
    }

    fun monthFlows(count: Int, last: YearMonth = currentMonth): List<MonthFlow> {
        return (count - 1 downTo 0).map { back ->
            val month = last.minusMonths(back.toLong())
            val flow = cashFlow(monthRange(month))
            MonthFlow(month, flow.incomeCents, flow.spentCents)
        }
    }

    fun overview(period: InsightsPeriod): InsightsOverview = overview(InsightsWindow(period))

    /** An earlier [window] has no budget pace and no payments due, which are about the month under way. */
    fun overview(window: InsightsWindow): InsightsOverview {
        val range = window.range(today, monthStart)
        val previous = window.previous(today, monthStart)
        val flow = cashFlow(range)
        val previousFlow = cashFlow(previous)
        val days = ChronoUnit.DAYS.between(range.start, range.endInclusive) + 1
        val previousDays = ChronoUnit.DAYS.between(previous.start, previous.endInclusive) + 1
        val pace = if (window.isCurrent) paceLines() else emptyList()
        return InsightsOverview(
            cashFlow = flow,
            previousCashFlow = previousFlow,
            months = if (window.month == null) monthFlows(6) else monthFlows(maxOf(6, window.period.months), window.month),
            dailyAverageCents = flow.spentCents / days,
            previousDailyAverageCents = previousFlow.spentCents / previousDays,
            dayOfMonth = budgetDay,
            daysInMonth = budgetPeriod.days,
            pace = pace,
            insights = insights(window, pace),
        )
    }

    /** How many times each category was spent from in the budget's [month]. */
    private fun expenseCounts(month: YearMonth): Map<String?, Int> {
        val ymd = data.budgetMonths.startOf(month).ymd()..data.budgetMonths.endOf(month).ymd()
        return classified.filter { (t, kind) -> kind == Kind.EXPENSE && t.date in ymd && t.amountCents < 0 }
            .groupingBy { it.first.categoryId }.eachCount()
    }

    /** This month's budgeted categories: overspent first, then everyday spending closest to its budget, then bills. */
    private fun paceLines(): List<PaceLine> {
        val counts = expenseCounts(budgetMonth)
        return data.budget
            .filter { it.budgetedCents > 0 }
            .map { PaceLine(it.categoryId, it.name, -it.spentCents, it.budgetedCents, it.availableCents, counts[it.categoryId] ?: 0) }
            .sortedWith(compareByDescending<PaceLine> { it.isOver }.thenByDescending { it.isEveryday }.thenByDescending { it.ratio })
    }

    /** What is left to spend this month and which categories won't last it. */
    fun monthOutlook(): MonthOutlook {
        val pace = paceLines()
        val warnings = pace.mapNotNull { line ->
            if (line.isOver) CategoryWarning(line, null) else runOut(line)?.let { CategoryWarning(line, it.date) }
        }
        // Last month counts too: early in a month nothing has been spent often enough to tell yet.
        val counts = expenseCounts(budgetMonth)
        val previousCounts = expenseCounts(budgetMonth.minusMonths(1))
        val everyday = data.budget.filter {
            maxOf(counts[it.categoryId] ?: 0, previousCounts[it.categoryId] ?: 0) >= PaceLine.EVERYDAY_TRANSACTIONS
        }
        return MonthOutlook(
            everydayLeftCents = everyday.sumOf { it.availableCents }.coerceAtLeast(0),
            everydayCount = everyday.size,
            dayOfMonth = budgetDay,
            daysInMonth = budgetPeriod.days,
            warnings = warnings,
            onTrackCount = pace.size - warnings.size,
            everydayCategoryIds = everyday.mapTo(mutableSetOf()) { it.categoryId },
        )
    }

    /** When the month's daily rate uses up [line]'s money and how far past it the month would end, or null if it lasts. */
    private fun runOut(line: PaceLine): Insight.OnPaceToOverspend? {
        if (line.isOver || !line.isEveryday || line.spentCents <= 0) return null
        val day = budgetDay
        val projected = line.spentCents * budgetPeriod.days / day
        if (projected <= line.fundsCents) return null
        val crossDay = (line.fundsCents * day + line.spentCents - 1) / line.spentCents
        val date = budgetPeriod.start.plusDays(crossDay.coerceIn(day.toLong(), budgetPeriod.days.toLong()) - 1)
        return Insight.OnPaceToOverspend(line.name, date, projected - line.fundsCents)
    }

    private fun insights(window: InsightsWindow, pace: List<PaceLine>): List<Insight> {
        val out = mutableListOf<Insight>()
        pace.forEach { line ->
            if (line.isOver) {
                out += Insight.Overspent(line.name, -line.availableCents)
            } else {
                runOut(line)?.let { out += it }
            }
        }
        val week = today..today.plusDays(6)
        var dueCount = 0
        var dueOut = 0L
        if (window.isCurrent) data.schedules.forEach { s ->
            val counts = s.accountId == null || s.accountId in scope
            if (!counts || (s.transferAccountId != null && s.transferAccountId in scope)) return@forEach
            val hits = s.dates.count { it in week }
            if (hits > 0 && s.amountCents < 0) {
                dueCount += hits
                dueOut -= s.amountCents * hits
            }
        }
        if (dueCount > 0) out += Insight.SchedulesDue(dueCount, dueOut)
        spending(window, InsightsGroupBy.CATEGORY).changes.firstOrNull { it.deltaCents > 0 }?.let {
            out += Insight.SpendingUp(it.name, it.deltaCents)
        }
        return out.take(MAX_INSIGHTS)
    }

    private fun keyOf(t: ActualTransaction, groupBy: InsightsGroupBy): Pair<String, String> = when (groupBy) {
        InsightsGroupBy.CATEGORY -> (t.categoryId ?: UNCATEGORIZED) to
            (data.categories[t.categoryId]?.name ?: t.categoryName ?: UNCATEGORIZED_NAME)
        InsightsGroupBy.GROUP -> {
            val category = data.categories[t.categoryId]
            (category?.groupId ?: UNCATEGORIZED) to (category?.groupName ?: UNCATEGORIZED_NAME)
        }
        InsightsGroupBy.PAYEE -> (t.payeeId ?: NO_PAYEE) to (t.payeeName?.takeIf(String::isNotBlank) ?: NO_PAYEE_NAME)
        InsightsGroupBy.TAG -> {
            val tags = TagBucketing.extractTags(t.notes.orEmpty()).sortedWith(String.CASE_INSENSITIVE_ORDER)
            if (tags.isEmpty()) UNTAGGED to UNTAGGED_NAME else tags.joinToString(" + ").let { ("tag:$it") to tags.joinToString(" + ") { tag -> "#$tag" } }
        }
        InsightsGroupBy.ACCOUNT -> t.accountId to (accountsById[t.accountId]?.name ?: t.accountId)
    }

    /** Each group's name, total and transactions. Money that adds to [kind] is positive: out for spending, in for income. */
    private fun totals(kind: Kind, range: ClosedRange<LocalDate>, groupBy: InsightsGroupBy): Map<String, Triple<String, Long, List<String>>> {
        val totals = linkedMapOf<String, Triple<String, Long, MutableList<String>>>()
        rows(range).forEach { (t, rowKind) ->
            if (rowKind != kind) return@forEach
            val cents = if (kind == Kind.INCOME) t.amountCents else -t.amountCents
            val (key, name) = keyOf(t, groupBy)
            val current = totals[key]
            if (current == null) {
                totals[key] = Triple(name, cents, mutableListOf(t.id))
            } else {
                current.third += t.id
                totals[key] = Triple(current.first, current.second + cents, current.third)
            }
        }
        return totals
    }

    fun spending(period: InsightsPeriod, groupBy: InsightsGroupBy): SpendingBreakdown =
        spending(InsightsWindow(period), groupBy)

    fun spending(window: InsightsWindow, groupBy: InsightsGroupBy): SpendingBreakdown =
        spending(window.range(today, monthStart), window.previous(today, monthStart), groupBy)

    fun spending(range: ClosedRange<LocalDate>, previous: ClosedRange<LocalDate>?, groupBy: InsightsGroupBy): SpendingBreakdown =
        breakdown(Kind.EXPENSE, range, previous, groupBy)

    /** Where the period's income came from, as [spending] shows where money went. */
    fun income(window: InsightsWindow, groupBy: InsightsGroupBy): SpendingBreakdown =
        breakdown(Kind.INCOME, window.range(today, monthStart), window.previous(today, monthStart), groupBy)

    private fun breakdown(
        kind: Kind, range: ClosedRange<LocalDate>, previous: ClosedRange<LocalDate>?, groupBy: InsightsGroupBy,
    ): SpendingBreakdown {
        val current = totals(kind, range, groupBy)
        val positive = current.filter { it.value.second > 0 }
        val total = positive.values.sumOf { it.second }
        val slices = positive.map { (key, value) ->
            SpendingSlice(key, value.first, value.second, if (total > 0) value.second.toDouble() / total else 0.0, value.third)
        }.sortedWith(compareByDescending<SpendingSlice> { it.cents }.thenBy { it.name })
        val changes = previous?.let { prev ->
            val before = totals(kind, prev, groupBy)
            (current.keys + before.keys).map { key ->
                SliceChange(
                    key,
                    current[key]?.first ?: before[key]?.first.orEmpty(),
                    current[key]?.second?.coerceAtLeast(0) ?: 0,
                    before[key]?.second?.coerceAtLeast(0) ?: 0,
                )
            }.filter { it.deltaCents != 0L }
                .sortedWith(compareByDescending<SliceChange> { kotlin.math.abs(it.deltaCents) }.thenBy { it.name })
        }.orEmpty()
        return SpendingBreakdown(total, slices, changes)
    }

    /** Expense categories by spending over the 12 months to [last], largest first: the trend's choices. */
    fun trendCategories(last: YearMonth = currentMonth): List<Pair<String, String>> {
        val range = monthRange(last.minusMonths(11)).start..minOf(today, monthRange(last).endInclusive)
        return spending(range, null, InsightsGroupBy.CATEGORY).slices.map { it.key to it.name }
    }

    /** Spending in one category (or all spending, for null) per month over the [count] months to [last]. */
    fun categoryTrend(categoryId: String?, count: Int = 12, last: YearMonth = currentMonth): CategoryTrend {
        val months = (count - 1 downTo 0).map { back ->
            val month = last.minusMonths(back.toLong())
            val ymd = monthRange(month).ymd()
            month to classified.filter { (t, kind) ->
                kind == Kind.EXPENSE && t.date in ymd && (categoryId == null || (t.categoryId ?: UNCATEGORIZED) == categoryId)
            }.sumOf { -it.first.amountCents }
        }
        val name = categoryId?.let { data.categories[it]?.name ?: if (it == UNCATEGORIZED) UNCATEGORIZED_NAME else it }
            ?: ALL_SPENDING_NAME
        return CategoryTrend(categoryId, name, months)
    }

    /** Spending per day of [month] (see [monthRange]), up to today for the current month. */
    fun heatmap(month: YearMonth): List<DaySpend> {
        val range = monthRange(month)
        val byDay = rows(range).groupBy { it.first.date }
        return generateSequence(range.start) { it.plusDays(1) }.takeWhile { it <= range.endInclusive }.map { day ->
            val rows = if (day <= today) byDay[day.ymd()].orEmpty() else emptyList()
            val (income, spending) = rows.partition { it.second == Kind.INCOME }
            DaySpend(
                day,
                spending.sumOf { -it.first.amountCents }.coerceAtLeast(0),
                spending.map { it.first.id },
                income.sumOf { it.first.amountCents }.coerceAtLeast(0),
                income.map { it.first.id },
            )
        }.toList()
    }

    fun topPayees(period: InsightsPeriod, count: Int = 5): List<SpendingSlice> =
        topPayees(InsightsWindow(period), count)

    fun topPayees(window: InsightsWindow, count: Int = 5): List<SpendingSlice> =
        topPayees(window.range(today, monthStart), count)

    fun topPayees(range: ClosedRange<LocalDate>, count: Int = 5): List<SpendingSlice> =
        spending(range, null, InsightsGroupBy.PAYEE).slices.take(count)

    /**
     * Net worth across the chosen accounts, or every open account. Past month ends are walked back from
     * today's balances by the transactions dated after them, so they agree with the balances shown.
     */
    fun netWorth(accountIds: Set<String>? = null, count: Int = 12): NetWorth {
        val chosen = accountIds?.takeIf { it.isNotEmpty() }
        val accounts = data.accounts.filter { if (chosen != null) it.id in chosen else !it.closed || it.balanceCents != 0L }
        val ids = accounts.map { it.id }.toSet()
        val total = accounts.sumOf { it.balanceCents }
        val history = data.transactions.filter { it.accountId in ids && !it.tombstone && !it.isParent }
        fun valueAt(day: LocalDate): Long {
            val ymd = day.ymd()
            return total - history.filter { it.date > ymd }.sumOf { it.amountCents }
        }
        val months = (count - 1 downTo 0).map { back ->
            val month = currentMonth.minusMonths(back.toLong())
            month to if (back == 0) total else valueAt(monthRange(month).endInclusive)
        }
        val balances = accounts.filter { it.balanceCents != 0L || !it.closed }
            .map { AccountBalance(it.id, it.name, it.balanceCents, it.offBudget, it.groupId, it.groupName) }
            .sortedByDescending { it.cents }
        return NetWorth(
            totalCents = total,
            quarterChangeCents = total - valueAt(today.minusMonths(3)),
            months = months,
            assetsCents = balances.filter { it.cents > 0 }.sumOf { it.cents },
            debtsCents = balances.filter { it.cents < 0 }.sumOf { it.cents },
            accounts = balances,
        )
    }

    /**
     * The balance of the accounts in scope at the end of this month: today's balance plus every scheduled
     * occurrence from today on. A transfer between two accounts in scope moves nothing.
     */
    fun forecast(): Forecast {
        val end = monthRange(currentMonth).endInclusive
        val start = data.accounts.filter { it.id in scope }.sumOf { it.balanceCents }
        val deltas = sortedMapOf<LocalDate, Long>()
        var occurrences = 0
        data.schedules.forEach { s ->
            val fromIn = s.accountId != null && s.accountId in scope
            val toIn = s.transferAccountId != null && s.transferAccountId in scope
            val amount = when {
                fromIn && toIn -> 0L
                fromIn -> s.amountCents
                toIn -> -s.amountCents
                s.accountId == null -> s.amountCents
                else -> return@forEach
            }
            s.dates.filter { !it.isBefore(today) && !it.isAfter(end) }.forEach { date ->
                occurrences++
                deltas[date] = (deltas[date] ?: 0L) + amount
            }
        }
        var running = start
        var low = start
        deltas.values.forEach { running += it; if (running < low) low = running }
        return Forecast(end, start, running, low, occurrences)
    }

    companion object {
        const val UNCATEGORIZED = "uncategorized"
        const val UNCATEGORIZED_NAME = "Uncategorized"
        const val NO_PAYEE = "no-payee"
        const val NO_PAYEE_NAME = "No payee"
        const val UNTAGGED = "untagged"
        const val UNTAGGED_NAME = "Untagged"
        const val ALL_SPENDING_NAME = "All spending"
        const val MAX_INSIGHTS = 4

        internal fun LocalDate.ymd(): Int = year * 10_000 + monthValue * 100 + dayOfMonth
    }
}
