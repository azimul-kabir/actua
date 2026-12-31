package com.azimulkabir.actua.ui.subscriptions

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.FiberNew
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.subscriptions.Cadence
import com.azimulkabir.actua.data.subscriptions.Subscription
import com.azimulkabir.actua.ui.components.ActuaCardDivider
import com.azimulkabir.actua.ui.components.ActuaEmptyState
import com.azimulkabir.actua.ui.components.ActuaFormRow
import com.azimulkabir.actua.ui.components.ActuaHeroAmount
import com.azimulkabir.actua.ui.components.ActuaHeroSize
import com.azimulkabir.actua.ui.components.ActuaListRow
import com.azimulkabir.actua.ui.components.ActuaLoading
import com.azimulkabir.actua.ui.components.ActuaModalBottomSheet
import com.azimulkabir.actua.ui.components.ActuaScreenHeader
import com.azimulkabir.actua.ui.components.ActuaSectionCard
import com.azimulkabir.actua.ui.components.ActuaSectionHeader
import com.azimulkabir.actua.ui.components.ActuaSheetAction
import com.azimulkabir.actua.ui.components.ActuaSheetCard
import com.azimulkabir.actua.ui.components.ActuaSheetContent
import com.azimulkabir.actua.ui.components.ActuaSheetTitle
import com.azimulkabir.actua.ui.components.ActuaTextButton
import com.azimulkabir.actua.ui.components.PageBackHandler
import com.azimulkabir.actua.ui.components.formatDate
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.navigation.floatingBarClearance
import com.azimulkabir.actua.ui.theme.Spacing
import kotlin.math.roundToLong

/** What the charges cost in a month, from their yearly costs so that weekly and yearly ones count fairly. */
internal fun monthlyCents(yearlyCents: Long): Long = (yearlyCents / 12.0).roundToLong()

/** Repeating charges, what they cost and what changed. [subscriptions] is null while it loads. */
@Composable
internal fun SubscriptionWatchScreen(
    subscriptions: List<Subscription>?,
    hiddenPayees: Set<String>,
    hideDecimalPlaces: Boolean,
    notify: Boolean,
    onNotifyChange: (Boolean) -> Unit,
    onHiddenChange: (payeeId: String, hidden: Boolean) -> Unit,
    onCreateSchedule: (Subscription) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var openedId by rememberSaveable { mutableStateOf<String?>(null) }
    fun money(cents: Long) = formatMoneyCents(cents, hideDecimalPlaces)

    PageBackHandler(onBack = onBack)
    Column(modifier.fillMaxSize()) {
        ActuaScreenHeader(title = stringResource(R.string.subscription_title), onBack = onBack)
        if (subscriptions == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ActuaLoading() }
            return@Column
        }
        val shown = subscriptions.filterNot { it.payeeId in hiddenPayees }
        val active = shown.filterNot { it.stopped }.sortedByDescending { it.yearlyCents }
        val changed = shown.filter { it.rise != null || it.isNew || it.stopped }
        val yearly = active.sumOf { it.yearlyCents }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("subscriptionWatch")
                .padding(bottom = floatingBarClearance() + Spacing.lg),
        ) {
            if (active.isEmpty()) {
                ActuaEmptyState(
                    Icons.Outlined.Autorenew, stringResource(R.string.subscription_none),
                    hint = stringResource(R.string.subscription_none_hint),
                ) { text ->
                    Column(Modifier.padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text(text, style = MaterialTheme.typography.titleMedium)
                        Secondary(stringResource(R.string.subscription_none_hint))
                    }
                }
            } else ActuaHeroAmount(
                amount = money(monthlyCents(yearly)),
                caption = stringResource(R.string.subscription_per_month),
                captionColor = MaterialTheme.colorScheme.onSurfaceVariant,
                size = ActuaHeroSize.Medium,
                supportingText = stringResource(R.string.subscription_per_year, money(yearly)),
                modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
            )
            if (changed.isNotEmpty()) {
                ActuaSectionHeader(stringResource(R.string.subscription_changes))
                ActuaSectionCard {
                    changed.forEachIndexed { index, item ->
                        if (index > 0) ActuaCardDivider()
                        ActuaListRow(
                            title = { Text(item.payeeName) },
                            subtitle = { Secondary(changeText(item, ::money)) },
                            leading = { Icon(changeIcon(item), null, tint = MaterialTheme.colorScheme.primary) },
                            onClick = { openedId = item.id },
                        )
                    }
                }
            }
            if (active.isNotEmpty()) {
                ActuaSectionHeader(stringResource(R.string.subscription_repeating))
                ActuaSectionCard {
                    active.forEachIndexed { index, item ->
                        if (index > 0) ActuaCardDivider(inset = Spacing.lg)
                        ActuaListRow(
                            title = { Text(item.payeeName) },
                            subtitle = {
                                Secondary(stringResource(R.string.subscription_next, cadenceLabel(item.cadence), formatDate(item.nextDate)))
                                if (item.cadence != Cadence.YEARLY) {
                                    Secondary(stringResource(R.string.subscription_per_year, money(item.yearlyCents)))
                                }
                            },
                            trailing = {
                                val amount = money(item.usualCents)
                                Text(
                                    if (item.varies) stringResource(R.string.subscription_about, amount) else amount,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(start = Spacing.md),
                                )
                            },
                            onClick = { openedId = item.id },
                        )
                    }
                }
            }
            ActuaSectionCard(Modifier.padding(top = Spacing.lg)) {
                ActuaFormRow(
                    icon = Icons.Outlined.NotificationsActive,
                    label = stringResource(R.string.subscription_notify),
                    value = null,
                    caption = stringResource(R.string.subscription_notify_caption),
                    checked = notify,
                    onClick = { onNotifyChange(!notify) },
                )
            }
            val hidden = subscriptions.filter { it.payeeId in hiddenPayees }.distinctBy { it.payeeId }
            if (hidden.isNotEmpty()) {
                ActuaSectionHeader(stringResource(R.string.subscription_hidden))
                ActuaSectionCard {
                    hidden.forEachIndexed { index, item ->
                        if (index > 0) ActuaCardDivider(inset = Spacing.lg)
                        ActuaListRow(
                            title = { Text(item.payeeName) },
                            trailing = {
                                ActuaTextButton(onClick = { onHiddenChange(item.payeeId, false) }) {
                                    Text(stringResource(R.string.subscription_show_again))
                                }
                            },
                        )
                    }
                }
            }
        }
        shown.firstOrNull { it.id == openedId }?.let { item ->
            SubscriptionSheet(
                item = item,
                money = ::money,
                onCreateSchedule = {
                    openedId = null
                    onCreateSchedule(item)
                },
                onHide = {
                    openedId = null
                    onHiddenChange(item.payeeId, true)
                },
                onDismiss = { openedId = null },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscriptionSheet(
    item: Subscription,
    money: (Long) -> String,
    onCreateSchedule: () -> Unit,
    onHide: () -> Unit,
    onDismiss: () -> Unit,
) {
    ActuaModalBottomSheet(onDismissRequest = onDismiss) {
        ActuaSheetContent {
            ActuaSheetTitle(item.payeeName)
            if (item.hasSchedule) Text(
                stringResource(R.string.subscription_has_schedule),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.xl),
            )
            ActuaSheetCard {
                if (!item.hasSchedule && !item.stopped) {
                    ActuaSheetAction(
                        stringResource(R.string.subscription_create_schedule), onCreateSchedule, icon = Icons.Outlined.EventAvailable,
                    )
                    ActuaCardDivider()
                }
                ActuaSheetAction(stringResource(R.string.subscription_hide), onHide, icon = Icons.Outlined.VisibilityOff)
            }
            ActuaSectionHeader(stringResource(R.string.subscription_payments))
            ActuaSheetCard {
                item.charges.asReversed().take(MAX_PAYMENTS).forEachIndexed { index, charge ->
                    if (index > 0) ActuaCardDivider(inset = Spacing.lg)
                    ActuaListRow(
                        title = { Text(formatDate(charge.date)) },
                        trailing = { Text(money(charge.cents), style = MaterialTheme.typography.bodyLarge) },
                    )
                }
            }
        }
    }
}

private const val MAX_PAYMENTS = 24

@Composable
private fun changeText(item: Subscription, money: (Long) -> String): String {
    val rise = item.rise
    return when {
        rise != null -> stringResource(R.string.subscription_rise, money(rise.fromCents), money(rise.toCents), money(rise.yearlyCents))
        item.stopped -> stringResource(R.string.subscription_stopped, formatDate(item.nextDate))
        item.likely -> stringResource(R.string.subscription_likely)
        else -> stringResource(R.string.subscription_new)
    }
}

private fun changeIcon(item: Subscription): ImageVector = when {
    item.rise != null -> Icons.AutoMirrored.Outlined.TrendingUp
    item.stopped -> Icons.Outlined.EventBusy
    else -> Icons.Outlined.FiberNew
}

@Composable
private fun cadenceLabel(cadence: Cadence): String = stringResource(cadence.label)

@get:StringRes
internal val Cadence.label: Int
    get() = when (this) {
        Cadence.WEEKLY -> R.string.subscription_weekly
        Cadence.EVERY_TWO_WEEKS -> R.string.subscription_two_weeks
        Cadence.MONTHLY -> R.string.subscription_monthly
        Cadence.YEARLY -> R.string.subscription_yearly
    }

@Composable
private fun Secondary(text: String) = Text(
    text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
)
