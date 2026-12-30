package com.azimulkabir.actua.ui.navigation

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.azimulkabir.actua.data.preferences.IconColorPreferences
import com.azimulkabir.actua.ui.theme.IconColor

/** The icon colors of the open budget, by category and account ID. */
internal class IconColorState(private val preferences: IconColorPreferences, private val budgetId: String?) {
    var categories by mutableStateOf(budgetId?.let(preferences::categories).orEmpty().known())
        private set
    var accounts by mutableStateOf(budgetId?.let(preferences::accounts).orEmpty().known())
        private set

    fun setCategory(id: String, color: IconColor?) {
        val budget = budgetId ?: return
        preferences.setCategory(budget, id, color?.key)
        categories = preferences.categories(budget).known()
    }

    fun setAccount(id: String, color: IconColor?) {
        val budget = budgetId ?: return
        preferences.setAccount(budget, id, color?.key)
        accounts = preferences.accounts(budget).known()
    }

    private fun Map<String, String>.known(): Map<String, IconColor> =
        mapNotNull { (id, key) -> IconColor.fromKey(key)?.let { id to it } }.toMap()
}

@Composable
internal fun rememberIconColorState(context: Context, budgetId: String?): IconColorState =
    remember(context, budgetId) { IconColorState(IconColorPreferences(context), budgetId) }
