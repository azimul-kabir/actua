package com.azimulkabir.actua.ui.year

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.insights.YearCard
import com.azimulkabir.actua.data.insights.YearStory
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.reports.insights.sliceName
import com.azimulkabir.actua.ui.theme.Spacing
import java.text.NumberFormat
import java.time.format.DateTimeFormatter

/** What a card may show. The story shows everything; a shared image shows neither unless the user turns it on. */
internal data class YearReveal(val amounts: Boolean = true, val payees: Boolean = true)

/** Whether [card] has any amount to show or hide. */
internal val YearCard.hasAmounts: Boolean
    get() = when (this) {
        is YearCard.Glance, is YearCard.Wins -> false
        else -> true
    }

private const val HIDDEN_AMOUNT = "••••"

/** The text of one [card], the same in the story and in a shared image. */
@Composable
internal fun YearCardContent(
    card: YearCard,
    story: YearStory,
    hideDecimals: Boolean,
    reveal: YearReveal,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val year = story.year.toString()
    // Hide balances is applied by the formatter itself, so it holds whatever [reveal] says.
    fun money(cents: Long, sign: Boolean = false) =
        if (reveal.amounts) formatMoneyCents(cents, hideDecimals, showPositiveSign = sign) else HIDDEN_AMOUNT
    fun percent(share: Double) = NumberFormat.getPercentInstance(locale).format(share)

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
        when (card) {
            is YearCard.Glance -> {
                Heading(stringResource(R.string.year_glance, year))
                Big(pluralStringResource(R.plurals.year_transactions, card.transactions, card.transactions))
                if (card.monthsBudgeted > 0) {
                    Big(pluralStringResource(R.plurals.year_months_budgeted, card.monthsBudgeted, card.monthsBudgeted))
                }
            }
            is YearCard.Flow -> {
                Heading(stringResource(R.string.year_flow))
                Line(stringResource(R.string.year_income), money(card.incomeCents))
                Line(stringResource(R.string.year_spent), money(card.spentCents))
                card.savingsRate?.let {
                    Body(if (it >= 0) stringResource(R.string.year_kept, percent(it)) else stringResource(R.string.year_more_out))
                }
            }
            is YearCard.Categories -> {
                Heading(stringResource(R.string.year_categories))
                card.top.forEach { Line(sliceName(it.key, it.name), money(it.cents), percent(it.share)) }
                card.changed?.let {
                    Body(stringResource(R.string.year_changed, sliceName(it.key, it.name), money(it.deltaCents, sign = true)))
                }
            }
            is YearCard.FavoritePayee -> {
                Heading(stringResource(R.string.year_payee))
                Big(if (reveal.payees) card.name else stringResource(R.string.year_payee_hidden))
                Body(pluralStringResource(R.plurals.year_visits, card.visits, card.visits))
                Body(stringResource(R.string.year_total_spent, money(card.cents)))
            }
            is YearCard.QuietMonth -> {
                Heading(stringResource(R.string.year_quiet))
                Big(card.month.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMM"), locale)))
                Body(stringResource(R.string.year_total_spent, money(card.cents)))
            }
            is YearCard.Worth -> {
                Heading(stringResource(R.string.year_worth))
                Line(stringResource(R.string.year_worth_start), money(card.startCents))
                Line(stringResource(if (story.inProgress) R.string.year_worth_now else R.string.year_worth_end), money(card.endCents))
            }
            is YearCard.Wins -> {
                Heading(stringResource(R.string.year_wins))
                if (card.goalsReached > 0) Big(pluralStringResource(R.plurals.year_goals, card.goalsReached, card.goalsReached))
                if (card.debtsPaidOff > 0) Big(pluralStringResource(R.plurals.year_debts, card.debtsPaidOff, card.debtsPaidOff))
                if (card.monthsWithinBudget > 0) {
                    Big(pluralStringResource(R.plurals.year_within_budget, card.monthsWithinBudget, card.monthsWithinBudget))
                }
            }
        }
    }
}

@Composable
private fun Heading(text: String) = Text(
    text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() },
)

@Composable
private fun Big(text: String) = Text(
    text, style = MaterialTheme.typography.headlineMedium, maxLines = 4, overflow = TextOverflow.Ellipsis,
)

@Composable
private fun Body(text: String) = Text(text, style = MaterialTheme.typography.bodyLarge)

/** A name over its amount, so neither is squeezed by a long name or a large font. */
@Composable
private fun Line(label: String, amount: String, share: String? = null) = Column(Modifier.fillMaxWidth()) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        share?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    }
    Text(amount, style = MaterialTheme.typography.headlineSmall)
}
