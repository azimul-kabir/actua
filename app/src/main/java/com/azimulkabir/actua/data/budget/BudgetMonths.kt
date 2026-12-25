package com.azimulkabir.actua.data.budget

import com.azimulkabir.actua.data.home.HomeSummaryPeriod
import com.azimulkabir.actua.data.home.MonthStartRule
import java.time.LocalDate
import java.time.YearMonth

/**
 * Which days each budget month covers. Actual's budget months are calendar months; with "Budget follows
 * month start day" on, a month runs from its start day to the day before the next one's, so with day 25
 * December is Dec 25 – Jan 24. Stored budget amounts keep their month; only the spending counted
 * in it changes.
 */
data class BudgetMonths(private val rule: MonthStartRule = MonthStartRule.CALENDAR_MONTH) {
    /** True when budget months are plain calendar months, as in Actual. */
    val isCalendar: Boolean get() = rule.isCalendarMonth

    fun monthOf(date: LocalDate): YearMonth =
        if (isCalendar) YearMonth.from(date) else HomeSummaryPeriod.containing(date, rule).anchorMonth(rule)

    fun startOf(month: YearMonth): LocalDate = if (isCalendar) month.atDay(1) else rule.startFor(month)

    fun endOf(month: YearMonth): LocalDate = startOf(month.plusMonths(1)).minusDays(1)

    fun periodOf(month: YearMonth) = HomeSummaryPeriod(startOf(month), endOf(month))

    fun current(today: LocalDate = LocalDate.now()): YearMonth = monthOf(today)

    /** The dates of [month] (`yyyy-MM`) when it isn't a calendar month, else null: what screens name it by. */
    fun customPeriod(month: String): HomeSummaryPeriod? =
        if (isCalendar) null else runCatching { periodOf(YearMonth.parse(month)) }.getOrNull()

    /** [month] (`yyyy-MM`) as a transaction list's month filter, see [MonthFilter]. */
    fun filterFor(month: String): String = customPeriod(month)?.let(MonthFilter::of) ?: month

    companion object {
        val CALENDAR = BudgetMonths()
    }
}

/** A transaction list's month filter: a calendar month (`yyyy-MM`) or the dates of a pay period (`yyyyMMdd..yyyyMMdd`). */
object MonthFilter {
    fun of(period: HomeSummaryPeriod): String = "${digits(period.start)}..${digits(period.endInclusive)}"

    /** Whether a transaction [date], in any form whose digits read `yyyyMMdd`, is inside [filter]. */
    fun matches(filter: String, date: String): Boolean {
        val day = date.filter(Char::isDigit)
        val dates = filter.split("..")
        return if (dates.size == 2) day.length == 8 && day >= dates[0] && day <= dates[1]
        else day.startsWith(filter.replace("-", ""))
    }

    private fun digits(date: LocalDate) =
        String.format(java.util.Locale.ROOT, "%04d%02d%02d", date.year, date.monthValue, date.dayOfMonth)
}
