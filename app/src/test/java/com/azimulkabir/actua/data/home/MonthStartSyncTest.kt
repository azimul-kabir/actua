package com.azimulkabir.actua.data.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class MonthStartSyncTest {
    @Test fun writesTheSharedFormatWithoutHolidays() {
        val rule = MonthStartRule(25, StartDayAdjustment.PREVIOUS_WORKING_DAY,
            linkedSetOf(DayOfWeek.SATURDAY, DayOfWeek.FRIDAY), setOf(LocalDate.of(2026, 12, 25)))
        assertEquals("""{"day":25,"adjustment":"previousWorkingDay","weekend":["fri","sat"]}""", MonthStartSync.encode(rule))
        assertEquals(rule.copy(holidays = emptySet()), MonthStartSync.decode(MonthStartSync.encode(rule)))
    }

    @Test fun everyAdjustmentAndWeekendSizeSurvivesARoundTrip() {
        for (adjustment in StartDayAdjustment.values()) {
            for (weekend in listOf(emptySet(), DayOfWeek.values().toSet())) {
                val rule = MonthStartRule(31, adjustment, weekend)
                assertEquals(rule, MonthStartSync.decode(MonthStartSync.encode(rule)))
            }
        }
    }

    @Test fun rejectsAnythingMissingOrUnknown() {
        listOf(
            "", "true", "{}",
            """{"day":0,"adjustment":"none","weekend":[]}""",
            """{"day":32,"adjustment":"none","weekend":[]}""",
            """{"day":"5","adjustment":"none","weekend":[]}""",
            """{"day":5,"adjustment":"nearest","weekend":[]}""",
            """{"day":5,"adjustment":"none","weekend":["funday"]}""",
            """{"day":5,"adjustment":"none","weekend":[6]}""",
            """{"day":5,"adjustment":"none"}""",
        ).forEach { assertNull(it, MonthStartSync.decode(it)) }
    }
}
