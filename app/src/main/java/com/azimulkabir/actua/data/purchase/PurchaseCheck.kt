package com.azimulkabir.actua.data.purchase

import com.azimulkabir.actua.data.insights.MonthOutlook
import java.time.LocalDate

/** An expense category as "Can I buy this?" sees it. Spent amounts are negative, as the budget stores them. */
data class PurchaseCategory(
    val id: String,
    val name: String,
    val availableCents: Long,
    val hidden: Boolean = false,
    val carriesMoney: Boolean = true,
    val carriesOverspending: Boolean = false,
    val nextBudgetedCents: Long = 0,
    val nextSpentCents: Long = 0,
)

/** A scheduled payment that is not entered yet. [cents] is positive; [categoryId] is null when its schedule has none. */
data class PurchaseBill(val categoryId: String?, val name: String, val date: LocalDate, val cents: Long)

/** The budget month a price is checked against. [bills] run to the end of the month after it. */
data class PurchaseBudget(
    val categories: List<PurchaseCategory>,
    val bills: List<PurchaseBill>,
    /** Null in a tracking budget, where there is no money to move. */
    val toBudgetCents: Long?,
    val outlook: MonthOutlook,
    val monthEnd: LocalDate,
    val nextMonthStart: LocalDate,
)

/** Somewhere a shortfall can come from; a null [categoryId] is To Budget. [cents] is what it can spare after its own bills. */
data class CoverSource(val categoryId: String?, val name: String?, val cents: Long)

/** What buying something for [priceCents] would do to [category]. */
data class PurchaseCheck(
    val category: PurchaseCategory,
    val priceCents: Long,
    /** The category's payments still due this budget month, soonest first. */
    val bills: List<PurchaseBill>,
    /** What the category has once those bills are paid, before this purchase. */
    val spendableCents: Long,
    /** Places that can cover the whole shortfall: To Budget first, then the categories with the most to spare. */
    val coverSources: List<CoverSource>,
    /** When next month's budgeted money makes it fit, or null when it doesn't. */
    val fitsOn: LocalDate?,
    /** Safe to spend each day now and after buying it, or null when the category doesn't count toward it. */
    val safePerDay: Pair<Long, Long>?,
    /** Payments due this month that no category is set for, so nothing here counts them. */
    val billsWithoutCategory: Int,
    /** False in a tracking budget, which has no money to move between categories. */
    val canMoveMoney: Boolean = true,
) {
    val billsCents: Long get() = bills.sumOf { it.cents }
    val leftCents: Long get() = spendableCents - priceCents
    val fits: Boolean get() = leftCents >= 0
    val shortCents: Long get() = (-leftCents).coerceAtLeast(0)
}

/** The check of [priceCents] against category [categoryId], or null when there is no such category or price. */
fun PurchaseBudget.check(categoryId: String, priceCents: Long): PurchaseCheck? {
    val category = categories.firstOrNull { it.id == categoryId } ?: return null
    if (priceCents <= 0) return null
    val (thisMonth, nextMonth) = bills.partition { !it.date.isAfter(monthEnd) }
    fun spendable(of: PurchaseCategory) = of.availableCents - thisMonth.filter { it.categoryId == of.id }.sumOf { it.cents }
    val spendable = spendable(category)
    val short = priceCents - spendable
    return PurchaseCheck(
        category = category,
        priceCents = priceCents,
        bills = thisMonth.filter { it.categoryId == categoryId }.sortedBy { it.date },
        spendableCents = spendable,
        coverSources = if (short <= 0 || toBudgetCents == null) emptyList() else buildList {
            if (toBudgetCents >= short) add(CoverSource(null, null, toBudgetCents))
            categories.filter { it.id != categoryId && !it.hidden }
                .map { CoverSource(it.id, it.name, spendable(it)) }
                .filter { it.cents >= short }
                .sortedByDescending { it.cents }
                .let(::addAll)
        },
        fitsOn = nextMonthStart.takeIf {
            short > 0 && category.nextBudgetedCents > 0 &&
                nextMonthSpendable(category, spendable, nextMonth) >= priceCents
        },
        safePerDay = if (short > 0 || categoryId !in outlook.everydayCategoryIds) null else {
            outlook.safePerDayCents to (outlook.everydayLeftCents - priceCents).coerceAtLeast(0) / outlook.daysLeft
        },
        billsWithoutCategory = thisMonth.count { it.categoryId == null },
        canMoveMoney = toBudgetCents != null,
    )
}

/** What the category has next month once this month's and next month's bills are paid. */
private fun nextMonthSpendable(category: PurchaseCategory, spendable: Long, nextMonth: List<PurchaseBill>): Long {
    val carried = when {
        spendable >= 0 -> if (category.carriesMoney) spendable else 0L
        else -> if (category.carriesOverspending) spendable else 0L
    }
    return carried + category.nextBudgetedCents + category.nextSpentCents -
        nextMonth.filter { it.categoryId == category.id }.sumOf { it.cents }
}
