package com.azimulkabir.actua.data.purchase

import android.content.Context
import androidx.core.content.edit

/** The category last checked in "Can I buy this?", for each budget. Kept on this device only. */
class PurchaseCheckPreferences(context: Context) {
    private val values = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun lastCategoryId(budgetId: String): String? = values.getString(budgetId, null)

    fun setLastCategoryId(budgetId: String, categoryId: String) = values.edit { putString(budgetId, categoryId) }

    companion object {
        const val NAME = "purchase_check"
    }
}
