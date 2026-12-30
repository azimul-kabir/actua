package com.azimulkabir.actua.data.transactions

import com.azimulkabir.actua.model.SplitLine
import com.azimulkabir.actua.model.Transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionRefFilterTest {
    private fun tx(id: String, accountId: String?, categoryId: String?, splits: List<SplitLine> = emptyList()) =
        Transaction(id, "2026-01-01", "Shop", "Food", "Everyday", -5, true, accountId = accountId, categoryId = categoryId, splits = splits)

    private val groceries = tx("1", "acc-1", "cat-1")
    private val rent = tx("2", "acc-2", "cat-2")
    private val split = tx("3", "acc-1", null, listOf(SplitLine(categoryId = "cat-1"), SplitLine(categoryId = "cat-3")))
    private val all = listOf(groceries, rent, split)

    @Test fun an_inactive_filter_matches_everything() {
        assertFalse(TransactionRefFilter().isActive)
        assertEquals(all, all.filter(TransactionRefFilter()::matches))
    }

    @Test fun category_filter_matches_by_id_including_split_lines() {
        assertEquals(listOf(groceries, split), all.filter(TransactionRefFilter(categoryId = "cat-1")::matches))
        assertEquals(listOf(split), all.filter(TransactionRefFilter(categoryId = "cat-3")::matches))
    }

    @Test fun account_filter_matches_by_id() {
        assertEquals(listOf(groceries, split), all.filter(TransactionRefFilter(accountId = "acc-1")::matches))
    }

    @Test fun both_filters_must_match() {
        assertEquals(listOf(rent), all.filter(TransactionRefFilter("cat-2", "acc-2")::matches))
        assertTrue(all.none(TransactionRefFilter("cat-2", "acc-1")::matches))
    }

    @Test fun payee_filter_matches_by_id_including_split_lines_and_never_by_name() {
        val fuel = groceries.copy(id = "4", payee = "Shell", payeeId = "pay-1")
        val sameName = groceries.copy(id = "5", payee = "Shell", payeeId = "pay-2", account = "Shell", category = "Shell", notes = "Shell")
        val splitWithShell = split.copy(id = "6", payee = "Split", splits = listOf(SplitLine(payeeId = "pay-3"), SplitLine(payeeId = "pay-1")))
        val rows = listOf(fuel, sameName, splitWithShell, rent)
        assertTrue(TransactionRefFilter(payeeId = "pay-1").isActive)
        assertEquals(listOf(fuel, splitWithShell), rows.filter(TransactionRefFilter(payeeId = "pay-1")::matches))
        assertEquals(listOf(fuel, splitWithShell), rows.filter(TransactionRefFilter(accountId = "acc-1", payeeId = "pay-1")::matches))
        assertTrue(rows.none(TransactionRefFilter(accountId = "acc-2", payeeId = "pay-1")::matches))
    }

    @Test fun deleted_rows_are_reported_missing() {
        val filter = TransactionRefFilter("cat-9", "acc-1", "pay-9")
        val missing = filter.missing(hasCategory = { it == "cat-1" }, hasAccount = { it == "acc-1" }, hasPayee = { it == "pay-1" })
        assertEquals(MissingRefs(category = true, account = false, payee = true), missing)
        assertTrue(missing.any)
        assertTrue(TransactionRefFilter(payeeId = "pay-9").missing({ true }, { true }, { false }).any)
        assertFalse(TransactionRefFilter().missing({ false }, { false }, { false }).any)
    }
}
