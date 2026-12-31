package com.azimulkabir.actua.data.notifications

import com.azimulkabir.actua.data.receipts.ReceiptDateStore
import com.azimulkabir.actua.data.receipts.ReceiptDates
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptReminderPlannerTest {
    private val zone = ZoneId.of("Asia/Dhaka")
    private fun morning(date: String, hour: Int = 9): ZonedDateTime = LocalDate.parse(date).atTime(hour, 0).atZone(zone)
    private fun plan(dates: ReceiptDates, now: ZonedDateTime, reminded: Set<String> = emptySet()) =
        ReceiptReminderPlanner.plan(mapOf("budget" to mapOf("txn" to dates)), reminded, now)

    @Test fun `each date gets one reminder ahead of it`() {
        val dates = ReceiptDates(returnBy = LocalDate.of(2027, 1, 14), warrantyUntil = LocalDate.of(2028, 12, 31))
        val planned = plan(dates, morning("2026-12-31", 12))
        assertEquals(
            listOf(ReceiptDateKind.RETURN to morning("2027-01-11"), ReceiptDateKind.WARRANTY to morning("2028-12-10")),
            planned.map { it.kind to it.triggerAt },
        )
    }

    @Test fun `lead days cross month ends and leap days`() {
        assertEquals(morning("2028-02-28"), plan(ReceiptDates(returnBy = LocalDate.of(2028, 3, 2)), morning("2028-01-01")).single().triggerAt)
        assertEquals(morning("2027-02-27"), plan(ReceiptDates(returnBy = LocalDate.of(2027, 3, 2)), morning("2027-01-01")).single().triggerAt)
        assertEquals(morning("2028-02-08"), plan(ReceiptDates(warrantyUntil = LocalDate.of(2028, 2, 29)), morning("2028-01-01")).single().triggerAt)
    }

    @Test fun `a date set inside its lead time is reminded about the next morning`() {
        val dates = ReceiptDates(returnBy = LocalDate.of(2027, 1, 2))
        assertEquals(morning("2027-01-01"), plan(dates, morning("2026-12-31", 12)).single().triggerAt)
        assertEquals(morning("2027-01-02"), plan(dates, morning("2027-01-02", 8)).single().triggerAt)
        assertTrue(plan(dates, morning("2027-01-02", 10)).isEmpty())
        assertTrue(plan(dates, morning("2027-01-03", 8)).isEmpty())
    }

    @Test fun `a sent reminder is not planned again until its date changes`() {
        val dates = ReceiptDates(returnBy = LocalDate.of(2027, 1, 14))
        val now = morning("2027-01-11", 10)
        val reminded = plan(dates, now).map { it.key }.toSet()
        assertTrue(plan(dates, now, reminded).isEmpty())
        val moved = ReceiptDates(returnBy = LocalDate.of(2027, 1, 20))
        assertEquals(morning("2027-01-17"), plan(moved, now, reminded).single().triggerAt)
        assertEquals(reminded, reminded - ReceiptReminderPlanner.keys(mapOf("budget" to mapOf("txn" to moved))))
    }

    @Test fun `a launch target names the budget and the transaction`() {
        assertEquals("budget" to "txn", ReceiptReminderLaunch.parse(ReceiptReminderLaunch.target("budget", "txn")))
        listOf(null, "", "budget", "budget/", "a/b/c").forEach { assertNull(ReceiptReminderLaunch.parse(it)) }
    }

    @Test fun `stored dates survive a round trip and damaged ones are left out`() {
        val dates = mapOf(
            "a" to ReceiptDates(returnBy = LocalDate.of(2027, 1, 14)),
            "b" to ReceiptDates(LocalDate.of(2028, 2, 29), LocalDate.of(2029, 2, 28)),
        )
        assertEquals(dates, ReceiptDateStore.decode(ReceiptDateStore.encode(dates)))
        assertEquals(
            mapOf("a" to ReceiptDates(returnBy = LocalDate.of(2027, 1, 14))),
            ReceiptDateStore.decode("""{"a":{"returnBy":"2027-01-14","warrantyUntil":"soon"},"../b":{"returnBy":"2027-01-14"},"c":{},"d":5}"""),
        )
        assertTrue(ReceiptDateStore.decode("not json").isEmpty())
    }
}
