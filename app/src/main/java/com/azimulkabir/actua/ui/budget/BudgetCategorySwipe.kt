package com.azimulkabir.actua.ui.budget

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.model.BudgetCategory

/** What swiping a budget category row does (#1373). */
enum class BudgetSwipeAction(val key: String, @StringRes val labelRes: Int) {
    NONE("none", R.string.settings_none),
    MOVE_MONEY("move_money", R.string.settings_swipe_budget_move_money);

    companion object {
        /** The action stored under [key], or [default] when it is missing or no longer exists. */
        fun fromKey(key: String?, default: BudgetSwipeAction): BudgetSwipeAction =
            entries.firstOrNull { it.key == key } ?: default
    }
}

val DefaultBudgetSwipeAction = BudgetSwipeAction.MOVE_MONEY

/** The saved [BudgetSwipeAction] as Compose state, so a change applies without recreating the activity. */
class BudgetSwipeState(context: Context) {
    private val preferences = DisplayPreferences(context.applicationContext)

    var action by mutableStateOf(BudgetSwipeAction.fromKey(preferences.budgetCategorySwipe, DefaultBudgetSwipeAction))
        private set

    fun update(action: BudgetSwipeAction) {
        preferences.budgetCategorySwipe = action.key
        this.action = action
    }
}

/**
 * Reads and changes the swipe setting; null in tests and other activities, where the default applies. A local
 * rather than parameters because the navigation composable is at the JVM method size limit.
 */
val LocalBudgetSwipeState = staticCompositionLocalOf<BudgetSwipeState?> { null }

/**
 * Whether a category row can swipe to Move money or Cover overspending. This matches the category
 * actions menu, which offers the action for expense categories that have a balance to move or an
 * overspending to cover.
 */
internal fun isBudgetSwipeable(category: BudgetCategory): Boolean = !category.isIncome && category.available != 0

/**
 * Wraps a budget category row so a swipe in either direction opens the existing move or cover
 * sheet for it. The swipe only opens the sheet, which asks for the amount and writes after
 * confirmation; the row always snaps back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BudgetCategorySwipeRow(
    category: BudgetCategory,
    action: BudgetSwipeAction,
    onMoveMoney: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (action == BudgetSwipeAction.NONE || !isBudgetSwipeable(category)) {
        content()
        return
    }
    val currentOnMoveMoney by rememberUpdatedState(onMoveMoney)
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled) currentOnMoveMoney()
            false
        },
    )
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            if (state.dismissDirection != SwipeToDismissBoxValue.Settled) {
                Box(
                    Modifier.fillMaxSize()
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 20.dp),
                    contentAlignment = if (state.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd,
                ) {
                    Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        },
    ) {
        Box(Modifier.background(MaterialTheme.colorScheme.background)) { content() }
    }
}
