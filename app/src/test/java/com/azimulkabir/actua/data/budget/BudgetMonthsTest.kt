package com.azimulkabir.actua.data.budget

import com.azimulkabir.actua.data.home.HomeSummaryPeriod
import com.azimulkabir.actua.data.home.MonthStartRule
import com.azimulkabir.actua.data.home.StartDayAdjustment
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetMonthsTest {
    private val payday = BudgetMonths(MonthStartRule(25))

    @Test fun calendarMonthsStayCalendarMonths() {
        assertTrue(BudgetMonths.CALENDAR.isCalendar)
        assertEquals(YearMonth.of(2027, 1), BudgetMonths.CALENDAR.monthOf(LocalDate.of(2027, 1, 5)))
        assertNull(BudgetMonths.CALENDAR.customPeriod("2027-01"))
        assertEquals("2027-01", BudgetMonths.CALENDAR.filterFor("2027-01"))
    }

    @Test fun aMonthRunsFromItsStartDayToTheDayBeforeTheNextOne() {
        val december = HomeSummaryPeriod(LocalDate.of(2026, 12, 25), LocalDate.of(2027, 1, 24))
        assertEquals(december, payday.customPeriod("2026-12"))
        assertEquals(YearMonth.of(2026, 11), payday.monthOf(LocalDate.of(2026, 12, 24)))
        assertEquals(YearMonth.of(2026, 12), payday.monthOf(LocalDate.of(2026, 12, 25)))
        assertEquals(YearMonth.of(2026, 12), payday.monthOf(LocalDate.of(2027, 1, 24)))
    }

    /** Every day must land in exactly one month, or spending would be lost or counted twice. */
    @Test fun everyDayBelongsToTheOneMonthWhosePeriodHoldsIt() {
        val rules = (1..31).flatMap { day -> StartDayAdjustment.entries.map { BudgetMonths(MonthStartRule(day, it)) } }
        for (months in rules) {
            var day = LocalDate.of(2027, 1, 1)
            while (day < LocalDate.of(2028, 4, 1)) {
                val month = months.monthOf(day)
                assertTrue("$months $day", day >= months.startOf(month) && day <= months.endOf(month))
                day = day.plusDays(1)
            }
        }
    }

    @Test fun filtersMatchEitherACalendarMonthOrAPeriodsDates() {
        assertTrue(MonthFilter.matches("2026-12", "2026-12-31"))
        assertFalse(MonthFilter.matches("2026-12", "2027-01-01"))
        val filter = payday.filterFor("2026-12")
        assertTrue(MonthFilter.matches(filter, "2026-12-25"))
        assertTrue(MonthFilter.matches(filter, "20270124"))
        assertFalse(MonthFilter.matches(filter, "2026-12-24"))
        assertFalse(MonthFilter.matches(filter, "2027-01-25"))
        assertFalse(MonthFilter.matches(filter, ""))
    }
}
