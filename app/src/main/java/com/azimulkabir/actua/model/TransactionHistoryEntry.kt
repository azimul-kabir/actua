package com.azimulkabir.actua.model

enum class HistoryKind { ADDED, EDITED, DELETED, RESTORED }

enum class HistoryField { AMOUNT, DATE, PAYEE, CATEGORY, ACCOUNT, NOTES, CLEARED, RECONCILED, SPLIT_LINES }

/** Why a history entry offers no undo. */
enum class UndoBlock { NOT_UNDOABLE, CHANGED_SINCE, UNKNOWN_VALUES, RECONCILED }

enum class HistoryUndoResult { DONE, CHANGED, ACCOUNT_DELETED }

sealed interface HistoryValue {
    data object Empty : HistoryValue
    data class Text(val value: String) : HistoryValue
    data class Money(val cents: Long) : HistoryValue

    /** An Actual YYYYMMDD day. */
    data class Day(val date: Int) : HistoryValue
    data class Flag(val value: Boolean) : HistoryValue
}

/** One changed field; [before] is null when the old value isn't in the budget's log. */
data class HistoryChange(val field: HistoryField, val before: HistoryValue?, val after: HistoryValue?)

/** One change to a transaction, as it was right after the change. */
data class TransactionHistoryEntry(
    val id: String,
    val transactionId: String,
    val kind: HistoryKind,
    val atMillis: Long,
    val payeeName: String?,
    val accountName: String,
    val categoryName: String?,
    val amountCents: Long,
    /** An Actual YYYYMMDD day. */
    val date: Int,
    val notes: String = "",
    val isSplit: Boolean = false,
    val changes: List<HistoryChange> = emptyList(),
    /** Null when the change can be undone. */
    val undoBlock: UndoBlock? = null,
)

data class TransactionHistoryPage(val entries: List<TransactionHistoryEntry>, val hasMore: Boolean)
