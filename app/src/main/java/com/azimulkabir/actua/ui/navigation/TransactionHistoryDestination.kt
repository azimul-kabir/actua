package com.azimulkabir.actua.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.azimulkabir.actua.data.ActuaRepository
import com.azimulkabir.actua.model.TransactionHistoryEntry
import com.azimulkabir.actua.model.TransactionHistoryPage
import com.azimulkabir.actua.ui.settings.TransactionHistoryScreen

/** How many changed transactions the History screen loads at a time. */
private const val HISTORY_PAGE_ROWS = 200

@Composable
internal fun TransactionHistoryDestination(
    repository: ActuaRepository,
    dataVersion: Int,
    hideDecimalPlaces: Boolean,
    onBack: () -> Unit,
    onUndo: (TransactionHistoryEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var deletedOnly by rememberSaveable { mutableStateOf(false) }
    var limit by rememberSaveable { mutableIntStateOf(HISTORY_PAGE_ROWS) }
    val page = rememberLoaded<TransactionHistoryPage?>(
        repository, dataVersion, limit, initial = null, selectionKey = deletedOnly,
    ) { repository.transactionHistory(limit, deletedOnly) }
    TransactionHistoryScreen(
        page = page,
        deletedOnly = deletedOnly,
        onDeletedOnlyChange = {
            deletedOnly = it
            limit = HISTORY_PAGE_ROWS
        },
        hideDecimalPlaces = hideDecimalPlaces,
        onBack = onBack,
        onUndo = onUndo,
        onShowOlder = { limit += HISTORY_PAGE_ROWS },
        modifier = modifier,
    )
}
