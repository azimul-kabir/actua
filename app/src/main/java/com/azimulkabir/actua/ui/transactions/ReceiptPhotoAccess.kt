package com.azimulkabir.actua.ui.transactions

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import com.azimulkabir.actua.data.receipts.ReceiptDates
import com.azimulkabir.actua.data.receipts.ReceiptPhoto

/**
 * Finds and removes the receipt photo kept with a transaction, and its return and warranty dates, by transaction
 * id. All do their file work off the main thread, as a photo can sit in a folder another app provides.
 */
internal class ReceiptPhotoAccess(
    val find: suspend (String) -> ReceiptPhoto?,
    val remove: (String) -> Unit,
    val findDates: suspend (String) -> ReceiptDates? = { null },
    val setDates: (String, ReceiptDates) -> Unit = { _, _ -> },
    /** The transaction a tapped reminder asks the receipts list to open, until the list has opened it. */
    val requested: MutableState<String?> = mutableStateOf(null),
)

/** Lets [TransactionDetailsSheet] show a kept photo wherever it opens; null where there are no photos to show. */
internal val LocalReceiptPhotoAccess = compositionLocalOf<ReceiptPhotoAccess?> { null }
