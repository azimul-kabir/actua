package com.azimulkabir.actua.ui.settings

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.azimulkabir.actua.R
import com.azimulkabir.actua.model.HistoryChange
import com.azimulkabir.actua.model.HistoryField
import com.azimulkabir.actua.model.HistoryKind
import com.azimulkabir.actua.model.HistoryUndoResult
import com.azimulkabir.actua.model.HistoryValue
import com.azimulkabir.actua.model.TransactionHistoryEntry
import com.azimulkabir.actua.model.TransactionHistoryPage
import com.azimulkabir.actua.model.UndoBlock
import com.azimulkabir.actua.ui.components.ActuaAlertDialog
import com.azimulkabir.actua.ui.components.ActuaEmptyState
import com.azimulkabir.actua.ui.components.ActuaFilterChip
import com.azimulkabir.actua.ui.components.ActuaGroupedItem
import com.azimulkabir.actua.ui.components.ActuaListRow
import com.azimulkabir.actua.ui.components.ActuaLoading
import com.azimulkabir.actua.ui.components.ActuaLoadingFade
import com.azimulkabir.actua.ui.components.ActuaScreenHeader
import com.azimulkabir.actua.ui.components.ActuaSectionHeader
import com.azimulkabir.actua.ui.components.ActuaTextButton
import com.azimulkabir.actua.ui.components.GroupPosition
import com.azimulkabir.actua.ui.components.MonetaryText
import com.azimulkabir.actua.ui.components.formatDate
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.components.formatStoredDate
import com.azimulkabir.actua.ui.components.listItemMotion
import com.azimulkabir.actua.ui.navigation.floatingBarClearance
import com.azimulkabir.actua.ui.theme.Spacing
import java.time.Instant
import java.time.ZoneId
import java.util.Date

/** Recent transaction changes, newest first, with a way back for each. [page] is null while it loads. */
@Composable
fun TransactionHistoryScreen(
    page: TransactionHistoryPage?,
    deletedOnly: Boolean,
    onDeletedOnlyChange: (Boolean) -> Unit,
    hideDecimalPlaces: Boolean,
    onBack: () -> Unit,
    onUndo: (TransactionHistoryEntry) -> Unit,
    onShowOlder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var shown by remember { mutableStateOf<TransactionHistoryEntry?>(null) }
    Column(modifier.fillMaxSize()) {
        ActuaScreenHeader(title = stringResource(R.string.settings_history), onBack = onBack)
        FlowRow(
            modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            ActuaFilterChip(
                selected = !deletedOnly,
                onClick = { onDeletedOnlyChange(false) },
                label = { Text(stringResource(R.string.history_filter_all)) },
            )
            ActuaFilterChip(
                selected = deletedOnly,
                onClick = { onDeletedOnlyChange(true) },
                label = { Text(stringResource(R.string.history_filter_deleted)) },
            )
        }
        ActuaLoadingFade(page, loading = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ActuaLoading() }
        }) { page ->
            val days = remember(page) {
                page.entries.groupBy { Instant.ofEpochMilli(it.atMillis).atZone(ZoneId.systemDefault()).toLocalDate() }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = floatingBarClearance() + Spacing.xl),
            ) {
                if (days.isEmpty()) {
                    item(key = "empty") {
                        ActuaEmptyState(
                            Icons.Outlined.History,
                            stringResource(if (deletedOnly) R.string.history_empty_deleted else R.string.history_empty),
                        ) {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(Spacing.screenHorizontal),
                            )
                        }
                    }
                }
                days.forEach { (day, entries) ->
                    item(key = "day-$day") { ActuaSectionHeader(formatDate(day)) }
                    itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
                        ActuaGroupedItem(GroupPosition.of(index, entries.size), listItemMotion(), dividerInset = Spacing.lg) {
                            HistoryRow(entry, hideDecimalPlaces, onClick = { shown = entry }, onUndo = { onUndo(entry) })
                        }
                    }
                }
                if (page.hasMore) {
                    item(key = "older") {
                        Box(Modifier.fillMaxWidth().padding(top = Spacing.md), contentAlignment = Alignment.Center) {
                            ActuaTextButton(onClick = onShowOlder) { Text(stringResource(R.string.history_show_older)) }
                        }
                    }
                }
            }
        }
    }
    shown?.let { entry ->
        HistoryDialog(
            entry = entry,
            hideDecimalPlaces = hideDecimalPlaces,
            onDismiss = { shown = null },
            onUndo = {
                shown = null
                onUndo(entry)
            },
        )
    }
}

@Composable
private fun HistoryRow(
    entry: TransactionHistoryEntry,
    hideDecimalPlaces: Boolean,
    onClick: () -> Unit,
    onUndo: () -> Unit,
) {
    ActuaListRow(
        title = {
            Text(
                entry.payeeName ?: stringResource(R.string.fs_no_payee),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        subtitle = {
            Text(
                listOf(stringResource(entry.kind.labelRes), timeOf(entry), entry.accountName)
                    .filter(String::isNotBlank).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = if (entry.kind == HistoryKind.DELETED) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (entry.changes.isNotEmpty()) {
                Text(
                    entry.changes.map { changeText(it, hideDecimalPlaces) }.joinToString("\n"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailing = {
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = Spacing.sm)) {
                MonetaryText(entry.amountCents, hideDecimalPlaces)
                if (entry.kind == HistoryKind.DELETED && entry.undoBlock == null) {
                    ActuaTextButton(onClick = onUndo) { Text(stringResource(R.string.restore)) }
                }
            }
        },
        onClick = onClick,
    )
}

@Composable
private fun HistoryDialog(
    entry: TransactionHistoryEntry,
    hideDecimalPlaces: Boolean,
    onDismiss: () -> Unit,
    onUndo: () -> Unit,
) {
    val details = buildList {
        add("${stringResource(entry.kind.labelRes)} · ${formatDate(dayOf(entry))} · ${timeOf(entry)}")
        add(detail(R.string.transaction_amount_label, formatMoneyCents(entry.amountCents, hideDecimalPlaces)))
        add(detail(R.string.transaction_date, formatStoredDate(entry.date.toString())))
        if (entry.accountName.isNotBlank()) add(detail(R.string.account_label, entry.accountName))
        entry.categoryName?.let { add(detail(R.string.category_label, it)) }
        if (entry.notes.isNotBlank()) add(detail(R.string.notes, entry.notes))
    }
    ActuaAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(entry.payeeName ?: stringResource(R.string.fs_no_payee)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                details.forEach { Text(it) }
                if (entry.changes.isNotEmpty()) {
                    Text(
                        stringResource(R.string.history_what_changed),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = Spacing.sm),
                    )
                    entry.changes.forEach { Text(changeText(it, hideDecimalPlaces)) }
                }
                entry.undoBlock?.explanationRes?.let {
                    Text(
                        stringResource(it),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Spacing.sm),
                    )
                }
            }
        },
        confirmButton = {
            if (entry.undoBlock == null) {
                ActuaTextButton(onClick = onUndo) {
                    Text(stringResource(if (entry.kind == HistoryKind.DELETED) R.string.restore else R.string.history_undo_change))
                }
            } else {
                ActuaTextButton(onClick = onDismiss) { Text(stringResource(R.string.fs_close)) }
            }
        },
        dismissButton = if (entry.undoBlock == null) {
            { ActuaTextButton(onClick = onDismiss) { Text(stringResource(R.string.fs_close)) } }
        } else null,
    )
}

@Composable
private fun detail(@StringRes label: Int, value: String) = stringResource(R.string.history_detail, stringResource(label), value)

@Composable
private fun changeText(change: HistoryChange, hideDecimalPlaces: Boolean): String {
    val label = stringResource(change.field.labelRes)
    val after = change.after ?: return label
    val now = valueText(after, hideDecimalPlaces)
    // The old value isn't in the log, so only the new one can be shown.
    val before = change.before ?: return stringResource(R.string.history_detail, label, now)
    return stringResource(R.string.history_change, label, valueText(before, hideDecimalPlaces), now)
}

@Composable
private fun valueText(value: HistoryValue, hideDecimalPlaces: Boolean): String = when (value) {
    HistoryValue.Empty -> stringResource(R.string.history_value_empty)
    is HistoryValue.Text -> value.value
    is HistoryValue.Money -> formatMoneyCents(value.cents, hideDecimalPlaces)
    is HistoryValue.Day -> formatStoredDate(value.date.toString())
    is HistoryValue.Flag -> stringResource(if (value.value) R.string.history_value_yes else R.string.history_value_no)
}

@Composable
private fun timeOf(entry: TransactionHistoryEntry): String =
    DateFormat.getTimeFormat(LocalContext.current).format(Date(entry.atMillis))

private fun dayOf(entry: TransactionHistoryEntry) =
    Instant.ofEpochMilli(entry.atMillis).atZone(ZoneId.systemDefault()).toLocalDate()

private val HistoryKind.labelRes: Int
    get() = when (this) {
        HistoryKind.ADDED -> R.string.history_added
        HistoryKind.EDITED -> R.string.history_edited
        HistoryKind.DELETED -> R.string.history_deleted
        HistoryKind.RESTORED -> R.string.history_restored
    }

private val HistoryField.labelRes: Int
    get() = when (this) {
        HistoryField.AMOUNT -> R.string.transaction_amount_label
        HistoryField.DATE -> R.string.transaction_date
        HistoryField.PAYEE -> R.string.payee
        HistoryField.CATEGORY -> R.string.category_label
        HistoryField.ACCOUNT -> R.string.account_label
        HistoryField.NOTES -> R.string.notes
        HistoryField.CLEARED -> R.string.transaction_cleared
        HistoryField.RECONCILED -> R.string.transaction_reconciled
        HistoryField.SPLIT_LINES -> R.string.history_split_changed
    }

private val UndoBlock.explanationRes: Int?
    get() = when (this) {
        UndoBlock.NOT_UNDOABLE -> null
        UndoBlock.CHANGED_SINCE -> R.string.history_blocked_changed
        UndoBlock.UNKNOWN_VALUES -> R.string.history_blocked_unknown
        UndoBlock.RECONCILED -> R.string.history_blocked_reconciled
    }

/** What the snackbar says after an undo. */
@StringRes
internal fun historyUndoMessage(kind: HistoryKind, result: HistoryUndoResult): Int = when (result) {
    HistoryUndoResult.DONE -> if (kind == HistoryKind.DELETED) R.string.history_done_restored else R.string.history_done_undone
    HistoryUndoResult.CHANGED -> R.string.undo_conflict
    HistoryUndoResult.ACCOUNT_DELETED -> R.string.history_blocked_account
}
