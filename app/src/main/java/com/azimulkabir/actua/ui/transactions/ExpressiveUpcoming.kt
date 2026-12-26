package com.azimulkabir.actua.ui.transactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Upcoming
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.schedules.DayDate
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.ui.components.ActuaGroupedItem
import com.azimulkabir.actua.ui.components.GroupPosition
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.components.listItemMotion
import com.azimulkabir.actua.ui.theme.AmountTypography
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.chevronRotation

/**
 * The scheduled transactions above the register, as one group: a header that opens and closes it, then a row for
 * each of [transactions]. It adds the items [upcomingSectionItemCount] counts. Only in Expressive.
 */
internal fun LazyListScope.expressiveUpcomingSection(
    transactions: List<Transaction>,
    expanded: Boolean,
    hideDecimalPlaces: Boolean,
    showAccount: Boolean,
    today: DayDate,
    onToggle: () -> Unit,
    onClick: (Transaction) -> Unit,
) {
    if (transactions.isEmpty()) return
    val count = 1 + if (expanded) transactions.size else 0
    item("upcoming-section-header") {
        ActuaGroupedItem(
            GroupPosition.of(0, count), listItemMotion().padding(top = Spacing.sm), dividerInset = TRANSACTION_DIVIDER_INSET,
        ) {
            UpcomingHeaderRow(transactions.size, transactions.sumOf { it.amountCents }, expanded, hideDecimalPlaces, onToggle)
        }
    }
    if (expanded) {
        itemsIndexed(transactions, key = { _, transaction -> transaction.id }) { index, transaction ->
            ActuaGroupedItem(GroupPosition.of(index + 1, count), listItemMotion(), dividerInset = TRANSACTION_DIVIDER_INSET) {
                UpcomingRow(transaction, hideDecimalPlaces, showAccount, today) { onClick(transaction) }
            }
        }
    }
}

@Composable
private fun UpcomingHeaderRow(
    count: Int,
    totalCents: Long,
    expanded: Boolean,
    hideDecimalPlaces: Boolean,
    onToggle: () -> Unit,
) {
    val state = stringResource(if (expanded) R.string.upcoming_section_expanded else R.string.upcoming_section_collapsed)
    val rotation by chevronRotation(expanded, collapsedDegrees = 0f, expandedDegrees = 180f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics(mergeDescendants = true) { stateDescription = state }
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
    ) {
        Icon(Icons.Outlined.Upcoming, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(LeadingIconSize))
        Spacer(Modifier.width(LeadingIconGap))
        Text(stringResource(R.string.upcoming_section_title, count), style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
        UpcomingAmount(totalCents, hideDecimalPlaces)
        Icon(Icons.Outlined.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Spacing.xs).size(24.dp).rotate(rotation))
    }
}

@Composable
private fun UpcomingRow(
    transaction: Transaction,
    hideDecimalPlaces: Boolean,
    showAccount: Boolean,
    today: DayDate,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val accent = if (transaction.isMissed) colors.error else colors.onSurfaceVariant
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.screenHorizontal, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            if (transaction.isMissed) Icons.Outlined.ErrorOutline else Icons.Outlined.Repeat,
            contentDescription = stringResource(if (transaction.isMissed) R.string.upcoming_missed else R.string.upcoming_upcoming),
            tint = accent,
            modifier = Modifier.padding(top = 2.dp).size(LeadingIconSize),
        )
        Spacer(Modifier.width(LeadingIconGap))
        Column(Modifier.weight(1f).padding(end = Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(transaction.payee.ifBlank { stringResource(R.string.transaction_unknown_payee) },
                style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            DayDate.fromYyyymmdd(transaction.date.toIntOrNull() ?: 0)?.let { due ->
                Text(upcomingDueLabel(today.daysUntil(due)), style = MaterialTheme.typography.bodyMedium,
                    color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            UpcomingAmount(transaction.amountCents, hideDecimalPlaces)
            if (showAccount && transaction.account.isNotBlank()) {
                Text(transaction.account, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
            }
            Text(formatTransactionDate(transaction.date), style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant, textAlign = TextAlign.End)
        }
    }
}

/** Lighter than a posted row's amount, which is extra bold in Expressive. */
@Composable
private fun UpcomingAmount(cents: Long, hideDecimalPlaces: Boolean) {
    Text(formatMoneyCents(cents, hideDecimalPlaces, showPositiveSign = true), style = AmountTypography.rowAmount,
        color = if (cents >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End)
}

/** How soon a schedule is due, [days] from today, in the words of the schedules widget. */
@Composable
private fun upcomingDueLabel(days: Int): String = when {
    days < 0 -> pluralStringResource(R.plurals.widget_days_overdue, -days, -days)
    days == 0 -> stringResource(R.string.widget_due_today)
    days == 1 -> stringResource(R.string.widget_due_tomorrow)
    else -> pluralStringResource(R.plurals.widget_due_in_days, days, days)
}

/** The size of a posted row's cleared mark and the gap after it, so both kinds of row line up. */
private val LeadingIconSize = 22.dp
private val LeadingIconGap = 10.dp
