package com.azimulkabir.actua.ui.receipts

import com.azimulkabir.actua.data.receipts.ReceiptDates
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiptDatesOrderTest {
    @Test fun `coming dates are soonest first and past ones latest first`() {
        val today = LocalDate.of(2027, 1, 14)
        val receipts = listOf(
            "warranty" to ReceiptDates(returnBy = today.minusDays(1), warrantyUntil = today.plusYears(1)),
            "long past" to ReceiptDates(returnBy = today.minusDays(90)),
            "today" to ReceiptDates(returnBy = today),
            "just past" to ReceiptDates(returnBy = today.minusDays(1)),
        )
        val (coming, past) = splitByDate(receipts, today)
        assertEquals(listOf("today", "warranty"), coming.map { it.first })
        assertEquals(listOf("just past", "long past"), past.map { it.first })
    }
}
