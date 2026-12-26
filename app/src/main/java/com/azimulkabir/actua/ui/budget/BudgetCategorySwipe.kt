package com.azimulkabir.actua.ui.budget

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.model.BudgetCategory
import com.azimulkabir.actua.ui.components.GroupPosition
import com.azimulkabir.actua.ui.components.InsetShape
import com.azimulkabir.actua.ui.components.SwipeActionBox
import com.azimulkabir.actua.ui.components.SwipeReveal
import com.azimulkabir.actua.ui.components.SwipeSide
import com.azimulkabir.actua.ui.components.expressiveGroupShape
import com.azimulkabir.actua.ui.components.expressiveRowGap
import com.azimulkabir.actua.ui.components.groupedItemShape
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.isExpressive

/** What swiping a budget category row in one direction does (#2147). */
enum class BudgetSwipeAction(val key: String, @StringRes val labelRes: Int) {
    NONE("none", R.string.settings_none),
    MOVE_MONEY("move_money", R.string.settings_swipe_budget_move_money),
    ADD_TRANSACTION("add_transaction", R.string.transaction_add),
    VIEW_TRANSACTIONS("view_transactions", R.string.budget_transactions_month);

    companion object {
        /** The action stored under [key], or [default] when it is missing or no longer exists. */
        fun fromKey(key: String?, default: BudgetSwipeAction): BudgetSwipeAction =
            entries.firstOrNull { it.key == key } ?: default
    }
}

val DefaultBudgetSwipeRight = BudgetSwipeAction.MOVE_MONEY
val DefaultBudgetSwipeLeft = BudgetSwipeAction.ADD_TRANSACTION

/** The saved swipe actions as Compose state, so a change applies without recreating the activity. */
class BudgetSwipeState(context: Context) {
    private val preferences = DisplayPreferences(context.applicationContext)

    var right by mutableStateOf(BudgetSwipeAction.fromKey(preferences.budgetSwipeRight, DefaultBudgetSwipeRight))
        private set
    var left by mutableStateOf(BudgetSwipeAction.fromKey(preferences.budgetSwipeLeft, DefaultBudgetSwipeLeft))
        private set

    fun updateRight(action: BudgetSwipeAction) {
        preferences.budgetSwipeRight = action.key
        right = action
    }

    fun updateLeft(action: BudgetSwipeAction) {
        preferences.budgetSwipeLeft = action.key
        left = action
    }
}

/**
 * Reads and changes the swipe settings; null in tests and other activities, where the defaults apply. A local
 * rather than parameters because the navigation composable is at the JVM method size limit.
 */
val LocalBudgetSwipeState = staticCompositionLocalOf<BudgetSwipeState?> { null }

/** Opens a new transaction with the category filled in; provided by the navigation. */
val LocalBudgetAddTransaction = staticCompositionLocalOf<((BudgetCategory) -> Unit)?> { null }

/**
 * Whether [action] applies to [category]. Income categories have no swipes. Moving money needs a balance to
 * move or an overspending to cover, as in the category actions menu; the other actions work on any balance.
 */
internal fun budgetSwipeApplies(action: BudgetSwipeAction, category: BudgetCategory): Boolean = when (action) {
    BudgetSwipeAction.NONE -> false
    BudgetSwipeAction.MOVE_MONEY -> !category.isIncome && category.available != 0
    BudgetSwipeAction.ADD_TRANSACTION, BudgetSwipeAction.VIEW_TRANSACTIONS -> !category.isIncome
}

/** The short text for [action] on this row; moving money reads "Cover overspending" when overspent. */
@StringRes
internal fun budgetSwipeLabelRes(action: BudgetSwipeAction, category: BudgetCategory): Int =
    if (action == BudgetSwipeAction.MOVE_MONEY) {
        if (category.available < 0) R.string.budget_cover_overspending else R.string.budget_move_money_plain
    } else {
        action.labelRes
    }

private fun BudgetSwipeAction.icon(): ImageVector = when (this) {
    BudgetSwipeAction.ADD_TRANSACTION -> Icons.Outlined.Add
    BudgetSwipeAction.VIEW_TRANSACTIONS -> Icons.AutoMirrored.Outlined.ReceiptLong
    BudgetSwipeAction.MOVE_MONEY, BudgetSwipeAction.NONE -> Icons.Outlined.SwapHoriz
}

/**
 * Wraps a budget category row so a swipe opens the screen or sheet chosen for that direction. Nothing is
 * written by the swipe itself; the row always snaps back. [content] also receives the actions as
 * accessibility custom actions, so they work without a gesture.
 */
@Composable
internal fun BudgetCategorySwipeRow(
    category: BudgetCategory,
    swipeRight: BudgetSwipeAction,
    swipeLeft: BudgetSwipeAction,
    onAction: (BudgetSwipeAction) -> Unit,
    /** The row's place in its card, or null for a full-width row. */
    cardPosition: GroupPosition?,
    /** The corners of a full-width row in the rounded edge-to-edge table, or null where rows are square. */
    bandShape: Shape? = null,
    content: @Composable (swipeActions: List<CustomAccessibilityAction>) -> Unit,
) {
    val right = swipeRight.takeIf { budgetSwipeApplies(it, category) } ?: BudgetSwipeAction.NONE
    val left = swipeLeft.takeIf { budgetSwipeApplies(it, category) } ?: BudgetSwipeAction.NONE
    val enabled = listOf(right, left).filter { it != BudgetSwipeAction.NONE }.distinct()
    if (enabled.isEmpty()) {
        content(emptyList())
        return
    }
    val customActions = enabled.map { action ->
        CustomAccessibilityAction(stringResource(budgetSwipeLabelRes(action, category))) { onAction(action); true }
    }
    // A card row draws its own screen margins, so the swipe is clipped to the card inside them.
    val cardInset = if (cardPosition != null) Spacing.screenHorizontal else 0.dp
    val cardTopInset = if (cardPosition != null && isExpressive()) expressiveRowGap(cardPosition) else 0.dp
    val clip = if (cardPosition != null) {
        val shape = if (isExpressive()) expressiveGroupShape(cardPosition)
        else groupedItemShape(cardPosition, MaterialTheme.shapes.large)
        Modifier.clip(InsetShape(shape, cardInset, cardTopInset))
    } else if (bandShape != null) {
        Modifier.clip(bandShape)
    } else {
        Modifier
    }
    val actionAt = { side: SwipeSide -> if (side == SwipeSide.Start) right else left }
    SwipeActionBox(
        startEnabled = right != BudgetSwipeAction.NONE,
        endEnabled = left != BudgetSwipeAction.NONE,
        onSwipe = { onAction(actionAt(it)) },
        reveal = { side, armed ->
            val action = actionAt(side)
            if (action != BudgetSwipeAction.NONE) {
                SwipeReveal(
                    side = side,
                    armed = armed,
                    icon = action.icon(),
                    label = stringResource(budgetSwipeLabelRes(action, category)),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    inset = cardInset,
                )
            }
        },
        modifier = clip,
        cardInset = cardInset,
        cardTopInset = cardTopInset,
    ) {
        // A card row and a rounded row are opaque themselves; painting behind its margins would leave a strip beside the reveal.
        val rowBackground = if (cardPosition == null && bandShape == null) Modifier.background(MaterialTheme.colorScheme.background) else Modifier
        Box(rowBackground) { content(customActions) }
    }
}
