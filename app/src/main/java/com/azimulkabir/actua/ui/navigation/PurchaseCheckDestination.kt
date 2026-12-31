package com.azimulkabir.actua.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.ActuaRepository
import com.azimulkabir.actua.data.purchase.PurchaseBudget
import com.azimulkabir.actua.data.purchase.PurchaseCheck
import com.azimulkabir.actua.data.purchase.PurchaseCheckPreferences
import com.azimulkabir.actua.data.receipts.ReceiptScanner
import com.azimulkabir.actua.model.PickerChoices
import com.azimulkabir.actua.ui.purchase.PurchaseCheckScreen
import com.azimulkabir.actua.ui.transactions.TransactionPrefill
import java.util.concurrent.atomic.AtomicBoolean

/** Loads what "Can I buy this?" needs. [onAdd] opens the transaction form with the price and category filled in. */
@Composable
internal fun PurchaseCheckDestination(
    repository: ActuaRepository,
    dataVersion: Int,
    categoryChoices: PickerChoices,
    hideDecimalPlaces: Boolean,
    conventionalAmountEntry: Boolean,
    scanner: ReceiptScanner?,
    onBack: () -> Unit,
    onMutate: (labelRes: Int, onChanged: () -> Unit, action: () -> Boolean) -> Unit,
    onAdd: (TransactionPrefill) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val budgetId = repository.activeMetadata?.id
    val preferences = remember(context) { PurchaseCheckPreferences(context) }
    val budget = rememberLoaded<PurchaseBudget?>(repository, dataVersion, initial = null) { repository.purchaseBudget() }
    // A second tap while the money is moving must not move it again.
    val covering = remember { AtomicBoolean(false) }
    fun prefill(check: PurchaseCheck) = TransactionPrefill(
        amountCents = check.priceCents,
        category = categoryChoices.labelOf(check.category.id, check.category.name),
    )
    PurchaseCheckScreen(
        budget = budget,
        categoryChoices = categoryChoices,
        lastCategoryId = remember(budgetId) { budgetId?.let(preferences::lastCategoryId) },
        hideDecimalPlaces = hideDecimalPlaces,
        conventionalAmountEntry = conventionalAmountEntry,
        scanner = scanner,
        onBack = onBack,
        onCategoryPicked = { id -> budgetId?.let { preferences.setLastCategoryId(it, id) } },
        onAdd = { onAdd(prefill(it)) },
        onCoverAndAdd = { check, source ->
            if (covering.compareAndSet(false, true)) onMutate(
                R.string.purchase_covering,
                {
                    covering.set(false)
                    onAdd(prefill(check))
                },
                {
                    var moved = false
                    try {
                        moved = repository.coverPurchase(source.categoryId, check.category.id, check.shortCents)
                        moved
                    } finally {
                        if (!moved) covering.set(false)
                    }
                },
            )
        },
        modifier = modifier,
    )
}
