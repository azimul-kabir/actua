package com.azimulkabir.actua.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.azimulkabir.actua.data.ActuaRepository
import com.azimulkabir.actua.data.receipts.ReceiptDates
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.ui.receipts.ReceiptDatesScreen
import com.azimulkabir.actua.ui.receipts.rememberRemindersOn
import com.azimulkabir.actua.ui.transactions.LocalReceiptPhotoAccess
import com.azimulkabir.actua.ui.transactions.TransactionDetailsSheet

/** Receipts with return and warranty dates (#2472). A tapped reminder opens its receipt here. */
@Composable
internal fun ReceiptDatesDestination(
    repository: ActuaRepository,
    dataVersion: Int,
    hideDecimalPlaces: Boolean,
    onBack: () -> Unit,
    onEdit: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val access = LocalReceiptPhotoAccess.current
    val remindersOn by rememberRemindersOn()
    // The access is renewed whenever a photo or its dates change.
    val receipts = rememberLoaded<List<Pair<Transaction, ReceiptDates>>?>(repository, dataVersion, access, initial = null) {
        repository.receiptsWithDates()
    }
    // By id, so the open sheet follows an edit and closes when its transaction is gone.
    var openedId by rememberSaveable { mutableStateOf<String?>(null) }
    var opened by remember { mutableStateOf<Transaction?>(null) }
    val requested = access?.requested?.value
    LaunchedEffect(requested) {
        if (requested == null) return@LaunchedEffect
        openedId = requested
        access?.requested?.value = null
    }
    LaunchedEffect(repository, openedId, dataVersion) {
        val id = openedId
        // Read by id, not from the list: removing the last date must not close the sheet it was removed in.
        opened = id?.let { repository.withBackgroundOperation { repository.reportTransactions(listOf(it)).firstOrNull() } }
    }
    ReceiptDatesScreen(
        receipts = receipts,
        hideDecimalPlaces = hideDecimalPlaces,
        remindersOn = remindersOn,
        onOpen = { openedId = it.id },
        onBack = onBack,
        modifier = modifier,
    )
    opened?.takeIf { it.id == openedId }?.let { transaction ->
        TransactionDetailsSheet(
            transaction = transaction,
            hideDecimalPlaces = hideDecimalPlaces,
            onDismiss = { openedId = null },
            onEdit = { openedId = null; onEdit(transaction) },
            onDelete = { openedId = null; onDelete(transaction) },
        )
    }
}
