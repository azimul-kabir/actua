package com.azimulkabir.actua.ui.purchase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.purchase.CoverSource
import com.azimulkabir.actua.data.purchase.PurchaseBudget
import com.azimulkabir.actua.data.purchase.PurchaseCheck
import com.azimulkabir.actua.data.purchase.check
import com.azimulkabir.actua.data.receipts.ReceiptScanner
import com.azimulkabir.actua.model.PickerChoices
import com.azimulkabir.actua.ui.components.ActuaCardDivider
import com.azimulkabir.actua.ui.components.ActuaFilterChip
import com.azimulkabir.actua.ui.components.ActuaHeroAmount
import com.azimulkabir.actua.ui.components.ActuaListRow
import com.azimulkabir.actua.ui.components.ActuaLoading
import com.azimulkabir.actua.ui.components.ActuaPrimaryActionBar
import com.azimulkabir.actua.ui.components.ActuaScreenHeader
import com.azimulkabir.actua.ui.components.ActuaSecondaryButton
import com.azimulkabir.actua.ui.components.ActuaSectionCard
import com.azimulkabir.actua.ui.components.ActuaSectionHeader
import com.azimulkabir.actua.ui.components.BalanceVisibility
import com.azimulkabir.actua.ui.components.CalculatorAmountSheet
import com.azimulkabir.actua.ui.components.formatDate
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.layoutAwareShape
import com.azimulkabir.actua.ui.transactions.PickerTextField

/**
 * "Can I buy this?": a price, a category, and what buying it would leave. [budget] is null while it loads. Nothing
 * is written until [onAdd], which opens the transaction form, or [onCoverAndAdd], which moves the money first.
 */
@Composable
internal fun PurchaseCheckScreen(
    budget: PurchaseBudget?,
    categoryChoices: PickerChoices,
    lastCategoryId: String?,
    hideDecimalPlaces: Boolean,
    conventionalAmountEntry: Boolean,
    scanner: ReceiptScanner?,
    onBack: () -> Unit,
    onCategoryPicked: (String) -> Unit,
    onAdd: (PurchaseCheck) -> Unit,
    onCoverAndAdd: (PurchaseCheck, CoverSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    var priceCents by rememberSaveable { mutableLongStateOf(0L) }
    var foundPrices by rememberSaveable { mutableStateOf(longArrayOf()) }
    var categoryId by rememberSaveable { mutableStateOf(lastCategoryId) }
    // With a scanner the page opens on its two photo buttons; the keypad would cover them.
    var showKeypad by rememberSaveable { mutableStateOf(scanner == null) }
    var coverFrom by rememberSaveable { mutableStateOf<String?>(null) }
    val category = categoryId?.let(categoryChoices::choiceById)?.takeIf { it.offered }
    val check = remember(budget, category, priceCents) { category?.let { budget?.check(it.id, priceCents) } }
    val source = check?.coverSources?.let { sources -> sources.firstOrNull { it.key == coverFrom } ?: sources.firstOrNull() }

    fun money(cents: Long) = formatMoneyCents(cents, hideDecimalPlaces)

    Column(modifier.fillMaxSize()) {
        ActuaScreenHeader(title = stringResource(R.string.purchase_title), onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("purchaseCheck")) {
            // The price is what the user typed, not a balance, so hiding balances leaves it readable.
            val price = formatMoneyCents(priceCents, hideDecimalPlaces, respectBalanceVisibility = false)
            ActuaHeroAmount(
                amount = price,
                caption = stringResource(R.string.purchase_price),
                captionColor = MaterialTheme.colorScheme.onSurfaceVariant,
                contentDescription = stringResource(R.string.purchase_price_description, price),
                onClickLabel = stringResource(R.string.purchase_edit_price),
                onClick = { showKeypad = true },
                footnote = stringResource(R.string.purchase_price_hint).takeIf { priceCents == 0L },
                modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
            )
            if (scanner != null) PriceTagButtons(
                scanner = scanner,
                onPrices = { prices ->
                    foundPrices = prices.toLongArray()
                    priceCents = prices.first()
                },
                onNoPrice = { showKeypad = true },
            )
            if (foundPrices.size > 1) {
                ActuaSectionHeader(stringResource(R.string.purchase_prices_found))
                FlowRow(
                    Modifier.padding(horizontal = Spacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    foundPrices.forEach { found ->
                        ActuaFilterChip(
                            selected = found == priceCents,
                            onClick = { priceCents = found },
                            label = { Text(formatMoneyCents(found, hideDecimalPlaces, respectBalanceVisibility = false)) },
                        )
                    }
                }
            }
            ActuaSectionCard(Modifier.padding(top = Spacing.lg)) {
                val income = remember(categoryChoices) { categoryChoices.labelsOfType(income = true) }
                val hideBalances = BalanceVisibility.hidden
                PickerTextField(
                    label = stringResource(R.string.purchase_category),
                    value = category?.label.orEmpty(),
                    options = remember(categoryChoices) { categoryChoices.labels.filterNot { it in income } },
                    sections = remember(categoryChoices) {
                        categoryChoices.sections.map { (group, labels) -> group to labels.filterNot { it in income } }
                            .filter { it.second.isNotEmpty() }
                    },
                    onValueChange = { label ->
                        categoryChoices.choice(label)?.let {
                            categoryId = it.id
                            coverFrom = null
                            onCategoryPicked(it.id)
                        }
                    },
                    supportingValues = remember(budget, categoryChoices, hideBalances, hideDecimalPlaces) {
                        if (hideBalances) emptyMap() else budget?.categories.orEmpty()
                            .associate { categoryChoices.labelOf(it.id, it.name) to money(it.availableCents) }
                    },
                    iconCategories = categoryChoices,
                    rowIcon = Icons.Outlined.Category,
                    placeholder = stringResource(R.string.purchase_category_placeholder),
                )
            }
            when {
                check != null -> PurchaseResult(check, source, hideDecimalPlaces, onCoverFrom = { coverFrom = it.key })
                budget != null || priceCents == 0L || category == null -> Text(
                    stringResource(R.string.purchase_start),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.lg),
                )
            }
        }
        if (check != null) {
            if (source != null) {
                ActuaSecondaryButton(
                    text = stringResource(R.string.purchase_add),
                    onClick = { onAdd(check) },
                    modifier = Modifier.padding(horizontal = Spacing.screenHorizontal).padding(top = Spacing.sm),
                )
                ActuaPrimaryActionBar(
                    text = stringResource(R.string.purchase_cover_and_add),
                    onClick = { onCoverAndAdd(check, source) },
                )
            } else {
                ActuaPrimaryActionBar(text = stringResource(R.string.purchase_add), onClick = { onAdd(check) })
            }
        }
    }
    if (showKeypad) CalculatorAmountSheet(
        title = stringResource(R.string.purchase_price),
        initialCents = priceCents,
        conventionalAmountEntry = conventionalAmountEntry,
        onDismiss = { showKeypad = false },
        onApply = {
            priceCents = it
            foundPrices = longArrayOf()
        },
    )
}

/** What [CoverSource] is remembered by while the page is open; To Budget has no category id. */
private val CoverSource.key: String get() = categoryId.orEmpty()

@Composable
private fun PriceTagButtons(scanner: ReceiptScanner, onPrices: (List<Long>) -> Unit, onNoPrice: () -> Unit) {
    val reader = rememberPriceTagReader(scanner, onPrices, onNoPrice)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.screenHorizontal).padding(top = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (reader.reading) {
            Row(
                Modifier.heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                ActuaLoading(Modifier.size(24.dp), strokeWidth = 2.dp)
                Text(stringResource(R.string.purchase_reading))
            }
        } else {
            ActuaSecondaryButton(
                stringResource(R.string.purchase_take_photo), reader.takePhoto, icon = Icons.Outlined.PhotoCamera,
            )
            ActuaSecondaryButton(
                stringResource(R.string.purchase_choose_image), reader.chooseImage, icon = Icons.Outlined.PhotoLibrary,
            )
        }
        Text(
            stringResource(R.string.purchase_photo_privacy),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PurchaseResult(
    check: PurchaseCheck,
    source: CoverSource?,
    hideDecimalPlaces: Boolean,
    onCoverFrom: (CoverSource) -> Unit,
) {
    fun money(cents: Long) = formatMoneyCents(cents, hideDecimalPlaces)
    val name = check.category.name
    val afterBills = check.bills.isNotEmpty()
    ResultCard(
        fits = check.fits,
        headline = if (check.fits) stringResource(R.string.purchase_fits)
        else stringResource(R.string.purchase_short, money(check.shortCents)),
        detail = when {
            check.fits && afterBills -> stringResource(R.string.purchase_left_after_bills, money(check.leftCents), name)
            check.fits -> stringResource(R.string.purchase_left, money(check.leftCents), name)
            afterBills -> stringResource(R.string.purchase_has_after_bills, name, money(check.spendableCents))
            else -> stringResource(R.string.purchase_has, name, money(check.spendableCents))
        },
    )
    check.fitsOn?.let { Note(stringResource(R.string.purchase_fits_on, formatDate(it))) }
    check.safePerDay?.let { (now, after) ->
        ActuaSectionCard(Modifier.padding(top = Spacing.md)) {
            ActuaListRow(
                title = { Text(stringResource(R.string.purchase_safe_to_spend)) },
                subtitle = { Secondary(stringResource(R.string.purchase_safe_change, money(now), money(after))) },
            )
        }
    }
    if (check.bills.isNotEmpty()) {
        ActuaSectionHeader(stringResource(R.string.purchase_bills))
        ActuaSectionCard {
            check.bills.forEachIndexed { index, bill ->
                if (index > 0) ActuaCardDivider(inset = Spacing.lg)
                ActuaListRow(
                    title = { Text(bill.name.ifBlank { stringResource(R.string.purchase_bill_unnamed) }) },
                    subtitle = { Secondary(formatDate(bill.date)) },
                    trailing = { Text(money(bill.cents), style = MaterialTheme.typography.bodyLarge) },
                )
            }
        }
    }
    if (check.billsWithoutCategory > 0) {
        Note(pluralStringResource(R.plurals.purchase_bills_without_category, check.billsWithoutCategory, check.billsWithoutCategory))
    }
    if (!check.fits && check.canMoveMoney) {
        if (check.coverSources.isEmpty()) {
            Note(stringResource(R.string.purchase_no_cover))
        } else {
            ActuaSectionHeader(stringResource(R.string.purchase_cover_from))
            ActuaSectionCard {
                Column(Modifier.selectableGroup()) {
                    check.coverSources.forEach { option -> CoverRow(option, option == source, ::money) { onCoverFrom(option) } }
                }
            }
        }
    }
}

@Composable
private fun ResultCard(fits: Boolean, headline: String, detail: String) {
    val colors = MaterialTheme.colorScheme
    val spoken = "$headline. $detail"
    Surface(
        shape = layoutAwareShape(28.dp),
        color = if (fits) colors.secondaryContainer else colors.errorContainer,
        contentColor = if (fits) colors.onSecondaryContainer else colors.onErrorContainer,
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = Spacing.screenHorizontal)
            .padding(top = Spacing.lg)
            .testTag("purchaseResult")
            // One sentence for a screen reader, read out again when the price or category changes it.
            .clearAndSetSemantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        Row(
            Modifier.padding(Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (fits) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline, contentDescription = null)
            Column {
                Text(headline, style = MaterialTheme.typography.titleLarge)
                Text(detail, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun CoverRow(option: CoverSource, selected: Boolean, money: (Long) -> String, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        RadioButton(selected = selected, onClick = null)
        Column {
            Text(option.name ?: stringResource(R.string.purchase_to_budget), style = MaterialTheme.typography.bodyLarge)
            Secondary(stringResource(R.string.purchase_to_spare, money(option.cents)))
        }
    }
}

@Composable
private fun Secondary(text: String) = Text(
    text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun Note(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
)
