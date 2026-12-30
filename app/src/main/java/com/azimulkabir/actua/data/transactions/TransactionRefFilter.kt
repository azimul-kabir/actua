package com.azimulkabir.actua.data.transactions

import com.azimulkabir.actua.model.Transaction

/**
 * A Transactions filter on one category, one account and/or one payee, held as ids so it keeps working when any
 * is renamed. A split matches when any of its lines uses the category, and when any has the payee.
 */
data class TransactionRefFilter(
    val categoryId: String? = null,
    val accountId: String? = null,
    val payeeId: String? = null,
) {
    val isActive: Boolean get() = categoryId != null || accountId != null || payeeId != null

    fun matches(transaction: Transaction): Boolean =
        (accountId == null || transaction.accountId == accountId) &&
            (categoryId == null || transaction.categoryId == categoryId || transaction.splits.any { it.categoryId == categoryId }) &&
            (payeeId == null || transaction.payeeId == payeeId || transaction.splits.any { it.payeeId == payeeId })

    /** The ids this filter names that [hasCategory], [hasAccount] or [hasPayee] no longer recognise (deleted since it was saved). */
    fun missing(
        hasCategory: (String) -> Boolean,
        hasAccount: (String) -> Boolean,
        hasPayee: (String) -> Boolean,
    ): MissingRefs =
        MissingRefs(
            category = categoryId != null && !hasCategory(categoryId),
            account = accountId != null && !hasAccount(accountId),
            payee = payeeId != null && !hasPayee(payeeId),
        )
}

/** Which of a saved filter's referenced rows no longer exist. */
data class MissingRefs(val category: Boolean = false, val account: Boolean = false, val payee: Boolean = false) {
    val any: Boolean get() = category || account || payee
}
