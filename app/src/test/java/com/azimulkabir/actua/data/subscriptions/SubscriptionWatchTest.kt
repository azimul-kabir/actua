package com.azimulkabir.actua.data.subscriptions

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionWatchTest {
    private val today = LocalDate.of(2026, 12, 20)
    private var nextId = 0

    private fun charge(date: LocalDate, cents: Long, payee: String = "Streaming") =
        Charge("t${nextId++}", date, cents, payee, payee, "checking")

    /** The last payment is on December 10, [amounts] oldest first. */
    private fun monthly(vararg amounts: Long, payee: String = "Streaming", last: LocalDate = LocalDate.of(2026, 12, 10)) =
        amounts.mapIndexed { index, cents -> charge(last.minusMonths((amounts.size - 1 - index).toLong()), cents, payee) }

    private fun find(
        charges: List<Charge>,
        schedules: Map<String, ScheduledCharge> = emptyMap(),
        latest: LocalDate = today,
    ) = SubscriptionWatch.find(charges, schedules, mapOf("checking" to latest), today)

    /** An old, unrelated payment, so that everything else isn't at the start of the history. */
    private val earlier = charge(LocalDate.of(2025, 1, 3), 4_200, "Hardware store")

    @Test fun `a monthly charge has a next date and a yearly cost`() {
        val found = find(monthly(1299, 1299, 1299, 1299, 1299)).single()
        assertEquals(Cadence.MONTHLY, found.cadence)
        assertEquals(1299L, found.usualCents)
        assertEquals(15_588L, found.yearlyCents)
        assertEquals(LocalDate.of(2027, 1, 10), found.nextDate)
        assertFalse(found.varies || found.likely || found.isNew || found.stopped || found.hasSchedule)
        assertNull(found.rise)
    }

    @Test fun `weekly and two weekly charges are told apart`() {
        fun every(days: Long) = (0L..5L).map { charge(today.minusDays(3 + days * it), 500) }
        assertEquals(Cadence.WEEKLY, find(every(7)).single().cadence)
        assertEquals(Cadence.EVERY_TWO_WEEKS, find(every(14)).single().cadence)
        assertEquals(26_000L, find(every(7)).single().yearlyCents)
    }

    @Test fun `a lasting price rise has the old and new amount and the yearly difference`() {
        val rise = find(monthly(1299, 1299, 1299, 1299, 1599, 1599)).single().rise!!
        assertEquals(1299L, rise.fromCents)
        assertEquals(1599L, rise.toCents)
        assertEquals(3600L, rise.yearlyCents)
        assertEquals(LocalDate.of(2026, 11, 10), rise.since)
    }

    @Test fun `one payment at a higher price is not a rise yet`() {
        val found = find(monthly(1299, 1299, 1299, 1299, 1599)).single()
        assertNull(found.rise)
        assertEquals(1299L, found.usualCents)
        assertFalse(found.varies)
    }

    @Test fun `the same rise keeps its key`() {
        val before = find(monthly(1299, 1299, 1299, 1599, 1599)).single()
        val after = find(monthly(1299, 1299, 1299, 1599, 1599, 1599)).single()
        assertEquals(listOf("rise:Streaming:1599"), before.changeKeys)
        assertEquals(before.changeKeys, after.changeKeys)
    }

    @Test fun `a cheaper price and an old rise are not reported`() {
        assertNull(find(monthly(1599, 1599, 1599, 1299, 1299)).single().rise)
        assertNull(find(monthly(1299, 1299, 1299, 1599, 1599, 1599, 1599, 1599, 1599, 1599)).single().rise)
    }

    @Test fun `a bill that varies has an average and no price alert`() {
        val found = find(monthly(4210, 5180, 6035, 7120, 8260, payee = "Electricity")).single()
        assertTrue(found.varies)
        assertNull(found.rise)
        assertEquals(6161L, found.usualCents)
        assertTrue(find(monthly(4210, 5180, 6035, payee = "Electricity")).isEmpty())
    }

    @Test fun `yearly charges are found and a rise needs no second year`() {
        fun yearly(vararg amounts: Long) = amounts.mapIndexed { index, cents ->
            charge(LocalDate.of(2026, 11, 2).minusYears((amounts.size - 1 - index).toLong()).plusDays(index.toLong()), cents, "Domain")
        }
        val same = find(yearly(4_000, 4_000)).single()
        assertEquals(Cadence.YEARLY, same.cadence)
        assertEquals(4_000L, same.yearlyCents)
        assertNull(same.rise)
        assertEquals(1_000L, find(yearly(4_000, 5_000)).single().rise!!.yearlyCents)
        assertTrue("a shop visited twice is not a subscription", find(yearly(4_000, 9_000)).isEmpty())
    }

    @Test fun `a skipped month doesn't end it`() {
        val charges = monthly(1299, 1299, 1299, 1299, 1299, 1299).filterNot { it.date.monthValue == 9 }
        val found = find(charges).single()
        assertEquals(Cadence.MONTHLY, found.cadence)
        assertEquals(5, found.charges.size)
    }

    @Test fun `a charge that didn't come has stopped, unless the account has nothing later`() {
        val charges = monthly(1299, 1299, 1299, 1299, last = LocalDate.of(2026, 10, 25))
        assertTrue(find(charges).single().stopped)
        assertFalse(find(charges, latest = LocalDate.of(2026, 11, 1)).single().stopped)
        assertTrue("forgotten after three months", find(monthly(1299, 1299, 1299, last = LocalDate.of(2026, 7, 1))).isEmpty())
    }

    @Test fun `a new payee is likely after its second charge`() {
        val second = find(monthly(999, 999) + earlier).single()
        assertTrue(second.likely && second.isNew)
        assertEquals(listOf("new:Streaming"), second.changeKeys)
        val third = find(monthly(999, 999, 999) + earlier).single()
        assertTrue(third.isNew)
        assertFalse(third.likely)
        assertTrue("two different amounts are two purchases", find(monthly(999, 1450) + earlier).isEmpty())
    }

    @Test fun `nothing is new at the start of the history`() {
        assertTrue(find(monthly(999, 999)).isEmpty())
        assertFalse(find(monthly(999, 999, 999)).single().isNew)
    }

    @Test fun `a subscription is found among a shop's other payments, across a price rise`() {
        val shopping = listOf(
            charge(LocalDate.of(2026, 9, 21), 2_310, "Shop"), charge(LocalDate.of(2026, 10, 2), 8_800, "Shop"),
            charge(LocalDate.of(2026, 12, 14), 640, "Shop"),
        )
        val found = find(monthly(899, 899, 899, 899, 1099, 1099, payee = "Shop") + shopping).single()
        assertEquals(6, found.charges.size)
        assertEquals(1099L, found.usualCents)
        assertEquals(899L, found.rise!!.fromCents)
        assertTrue(find(shopping).isEmpty())
    }

    @Test fun `a charge above its schedule is a rise`() {
        val charges = monthly(1599, 1599, 1599)
        val exact = find(charges, mapOf("Streaming" to ScheduledCharge(1299))).single()
        assertTrue(exact.hasSchedule)
        assertEquals(1299L, exact.rise!!.fromCents)
        assertNull(find(charges, mapOf("Streaming" to ScheduledCharge(1550, toleranceCents = 116))).single().rise)
        assertNull(find(charges, mapOf("Streaming" to ScheduledCharge(null))).single().rise)
    }
}
