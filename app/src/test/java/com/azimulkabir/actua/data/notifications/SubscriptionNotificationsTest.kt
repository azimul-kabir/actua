package com.azimulkabir.actua.data.notifications

import com.azimulkabir.actua.data.subscriptions.Cadence
import com.azimulkabir.actua.data.subscriptions.Charge
import com.azimulkabir.actua.data.subscriptions.PriceRise
import com.azimulkabir.actua.data.subscriptions.Subscription
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionNotificationsTest {
    private val date = LocalDate.of(2026, 12, 10)
    private val risen = Subscription(
        charges = listOf(Charge("t1", date, 1599, "streaming", "Streaming", "checking")),
        cadence = Cadence.MONTHLY, usualCents = 1599, varies = false, likely = false, isNew = false, stopped = false,
        rise = PriceRise(1299, 1599, date, Cadence.MONTHLY), hasSchedule = false,
    )

    @Test fun `the first look at a budget sends nothing`() {
        assertTrue(SubscriptionNotifications.unreported(listOf(risen), reported = null, hiddenPayees = emptySet()).isEmpty())
    }

    @Test fun `a change is sent once and again only for another price`() {
        assertEquals(listOf(risen), SubscriptionNotifications.unreported(listOf(risen), emptySet(), emptySet()))
        val reported = risen.changeKeys.toSet()
        assertTrue(SubscriptionNotifications.unreported(listOf(risen), reported, emptySet()).isEmpty())
        val again = risen.copy(rise = PriceRise(1599, 1799, date, Cadence.MONTHLY))
        assertEquals(listOf(again), SubscriptionNotifications.unreported(listOf(again), reported, emptySet()))
    }

    @Test fun `a hidden payee is never sent`() {
        assertTrue(SubscriptionNotifications.unreported(listOf(risen), emptySet(), setOf("streaming")).isEmpty())
    }
}
