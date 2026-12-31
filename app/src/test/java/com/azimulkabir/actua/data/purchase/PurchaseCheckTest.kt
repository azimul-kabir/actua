package com.azimulkabir.actua.data.purchase

import com.azimulkabir.actua.data.insights.MonthOutlook
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PurchaseCheckTest {
    private val monthEnd = LocalDate.of(2026, 12, 31)
    private val nextMonth = LocalDate.of(2027, 1, 1)

    // 17 days to go with 510.00 left in Clothes and Groceries: 30.00 a day.
    private val outlook = MonthOutlook(
        everydayLeftCents = 51_000, everydayCount = 2, dayOfMonth = 15, daysInMonth = 31,
        warnings = emptyList(), onTrackCount = 2, everydayCategoryIds = setOf("clothes", "food"),
    )

    private fun category(id: String, available: Long, next: Long = 0, nextSpent: Long = 0, hidden: Boolean = false, carriesOverspending: Boolean = false) =
        PurchaseCategory(id, id, available, hidden, carriesOverspending = carriesOverspending, nextBudgetedCents = next, nextSpentCents = nextSpent)

    private fun bill(category: String?, cents: Long, date: LocalDate = LocalDate.of(2026, 12, 20)) =
        PurchaseBill(category, "Bill", date, cents)

    private fun budget(vararg categories: PurchaseCategory, bills: List<PurchaseBill> = emptyList(), toBudget: Long? = 0) =
        PurchaseBudget(categories.toList(), bills, toBudget, outlook, monthEnd, nextMonth)

    @Test
    fun `a price that fits leaves what is not needed for bills`() {
        val check = budget(
            category("clothes", 10_000),
            bills = listOf(bill("clothes", 2_500), bill("food", 9_000), bill("clothes", 4_000, nextMonth)),
        ).check("clothes", 6_000)!!
        assertTrue(check.fits)
        assertEquals(7_500L, check.spendableCents)
        assertEquals(1_500L, check.leftCents)
        assertEquals(listOf(2_500L), check.bills.map { it.cents })
        assertEquals(0L, check.shortCents)
        assertTrue(check.coverSources.isEmpty())
        assertNull(check.fitsOn)
    }

    @Test
    fun `spending the last cent still fits`() {
        assertTrue(budget(category("clothes", 5_000)).check("clothes", 5_000)!!.fits)
        assertEquals(1L, budget(category("clothes", 5_000)).check("clothes", 5_001)!!.shortCents)
    }

    @Test
    fun `bills can leave a category short before anything is bought`() {
        val check = budget(category("clothes", 1_000), bills = listOf(bill("clothes", 3_000))).check("clothes", 500)!!
        assertEquals(-2_000L, check.spendableCents)
        assertEquals(2_500L, check.shortCents)
    }

    @Test
    fun `only places that can spare the whole shortfall cover it, To Budget first`() {
        val check = budget(
            category("clothes", 1_000), category("fun", 9_000), category("food", 30_000), category("old", 90_000, hidden = true),
            category("gifts", 4_000), category("rent", 10_000),
            bills = listOf(bill("rent", 9_500)),
            toBudget = 5_000,
        ).check("clothes", 6_000)!!
        assertEquals(5_000L, check.shortCents)
        assertEquals(listOf(null, "food", "fun"), check.coverSources.map { it.categoryId })
        assertEquals(listOf(5_000L, 30_000L, 9_000L), check.coverSources.map { it.cents })
    }

    @Test
    fun `a tracking budget has nowhere to move money from`() {
        val check = budget(category("clothes", 0), category("food", 9_000), toBudget = null).check("clothes", 100)!!
        assertTrue(check.coverSources.isEmpty())
        assertFalse(check.canMoveMoney)
    }

    @Test
    fun `next month's money is offered only when it is enough after its own bills`() {
        fun fitsOn(category: PurchaseCategory, bills: List<PurchaseBill> = emptyList()) =
            budget(category, bills = bills).check("clothes", 6_000)!!.fitsOn
        assertEquals(nextMonth, fitsOn(category("clothes", 1_000, next = 5_000)))
        assertNull(fitsOn(category("clothes", 1_000, next = 4_999)))
        // Nothing budgeted yet, or a bill that needs it.
        assertNull(fitsOn(category("clothes", 1_000)))
        assertNull(fitsOn(category("clothes", 1_000, next = 5_000), listOf(bill("clothes", 100, nextMonth))))
        assertNull(fitsOn(category("clothes", 1_000, next = 5_000, nextSpent = -100)))
        // Overspending is only taken from next month when the category carries it over.
        assertEquals(nextMonth, fitsOn(category("clothes", -1_000, next = 6_000)))
        assertNull(fitsOn(category("clothes", -1_000, next = 6_000, carriesOverspending = true)))
    }

    @Test
    fun `safe to spend changes only for an everyday category`() {
        val budget = budget(category("clothes", 20_000), category("rent", 90_000))
        assertEquals(3_000L to 2_500L, budget.check("clothes", 8_500)!!.safePerDay)
        assertNull(budget.check("rent", 8_500)!!.safePerDay)
        assertNull(budget.check("clothes", 20_001)!!.safePerDay)
    }

    @Test
    fun `payments without a category are counted but not subtracted`() {
        val check = budget(category("clothes", 5_000), bills = listOf(bill(null, 900), bill(null, 900, nextMonth))).check("clothes", 5_000)!!
        assertTrue(check.fits)
        assertEquals(1, check.billsWithoutCategory)
    }

    @Test
    fun `there is no result without a price or a known category`() {
        val budget = budget(category("clothes", 5_000))
        assertNull(budget.check("clothes", 0))
        assertNull(budget.check("gone", 100))
    }
}
