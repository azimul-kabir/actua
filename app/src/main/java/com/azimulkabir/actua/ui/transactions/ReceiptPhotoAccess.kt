package com.azimulkabir.actua.ui.transactions

import androidx.compose.runtime.compositionLocalOf
import com.azimulkabir.actua.data.receipts.ReceiptPhoto

/**
 * Finds and removes the receipt photo kept with a transaction, by transaction id. Both do their file work off
 * the main thread, as a photo can sit in a folder another app provides.
 */
internal class ReceiptPhotoAccess(
    val find: suspend (String) -> ReceiptPhoto?,
    val remove: (String) -> Unit,
)

/** Lets [TransactionDetailsSheet] show a kept photo wherever it opens; null where there are no photos to show. */
internal val LocalReceiptPhotoAccess = compositionLocalOf<ReceiptPhotoAccess?> { null }
