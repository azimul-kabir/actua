package com.azimulkabir.actua.ui.receipts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.receipts.ReceiptDates
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.ui.components.ActuaCardDivider
import com.azimulkabir.actua.ui.components.ActuaEmptyState
import com.azimulkabir.actua.ui.components.ActuaListRow
import com.azimulkabir.actua.ui.components.ActuaLoading
import com.azimulkabir.actua.ui.components.ActuaScreenHeader
import com.azimulkabir.actua.ui.components.ActuaSectionCard
import com.azimulkabir.actua.ui.components.ActuaSectionHeader
import com.azimulkabir.actua.ui.components.PageBackHandler
import com.azimulkabir.actua.ui.components.formatDate
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.navigation.floatingBarClearance
import com.azimulkabir.actua.ui.theme.Spacing
import java.time.LocalDate

/** Receipts with a date still to come, soonest first, then those whose dates have all passed, latest first. */
internal fun <T> splitByDate(receipts: List<Pair<T, ReceiptDates>>, today: LocalDate): Pair<List<Pair<T, ReceiptDates>>, List<Pair<T, ReceiptDates>>> {
    val (coming, past) = receipts.partition { it.second.next(today) != null }
    return coming.sortedBy { it.second.next(today) } to past.sortedByDescending { it.second.last }
}

/** The kept receipts with a return or warranty date. [receipts] is null while they load. */
@Composable
internal fun ReceiptDatesScreen(
    receipts: List<Pair<Transaction, ReceiptDates>>?,
    hideDecimalPlaces: Boolean,
    remindersOn: Boolean,
    onOpen: (Transaction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    PageBackHandler(onBack = onBack)
    Column(modifier.fillMaxSize()) {
        ActuaScreenHeader(title = stringResource(R.string.receipt_dates_title), onBack = onBack)
        if (receipts == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ActuaLoading() }
            return@Column
        }
        val (coming, past) = splitByDate(receipts, today)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = floatingBarClearance() + Spacing.lg),
        ) {
            if (!remindersOn) RemindersOffNotice(Modifier.padding(horizontal = Spacing.screenHorizontal))
            if (receipts.isEmpty()) {
                val hint = stringResource(R.string.receipt_dates_none_hint)
                ActuaEmptyState(
                    Icons.AutoMirrored.Outlined.ReceiptLong, stringResource(R.string.receipt_dates_none), hint = hint,
                ) { text ->
                    Column(Modifier.padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text(text, style = MaterialTheme.typography.titleMedium)
                        Secondary(hint)
                    }
                }
            }
            Section(stringResource(R.string.receipt_dates_upcoming), coming, hideDecimalPlaces, onOpen)
            Section(stringResource(R.string.receipt_dates_past), past, hideDecimalPlaces, onOpen)
        }
    }
}

@Composable
private fun Section(
    title: String, receipts: List<Pair<Transaction, ReceiptDates>>, hideDecimalPlaces: Boolean, onOpen: (Transaction) -> Unit,
) {
    if (receipts.isEmpty()) return
    ActuaSectionHeader(title)
    ActuaSectionCard {
        receipts.forEachIndexed { index, (transaction, dates) ->
            if (index > 0) ActuaCardDivider(inset = Spacing.lg)
            ActuaListRow(
                title = { Text(transaction.payee.ifBlank { stringResource(R.string.receipt_photo_title) }) },
                subtitle = {
                    dates.returnBy?.let { Secondary(stringResource(R.string.receipt_dates_return_by, formatDate(it))) }
                    dates.warrantyUntil?.let { Secondary(stringResource(R.string.receipt_dates_warranty_until, formatDate(it))) }
                },
                trailing = {
                    Text(
                        formatMoneyCents(transaction.amountCents, hideDecimalPlaces),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = Spacing.md),
                    )
                },
                onClick = { onOpen(transaction) },
            )
        }
    }
}

@Composable
private fun Secondary(text: String) = Text(
    text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
)
