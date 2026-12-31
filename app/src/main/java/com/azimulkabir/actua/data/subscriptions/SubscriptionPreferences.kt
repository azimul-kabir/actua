package com.azimulkabir.actua.data.subscriptions

import android.content.Context
import androidx.core.content.edit

/** Subscription watch's choices for each budget, kept on this device and never synced. */
class SubscriptionPreferences(context: Context) {
    private val values = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    /** Notify about price rises and new repeating charges, in every budget. */
    var notify: Boolean
        get() = values.getBoolean(NOTIFY, false)
        set(value) = values.edit { putBoolean(NOTIFY, value) }

    /** Payee ids marked "Not a subscription". */
    fun hiddenPayees(budgetId: String): Set<String> = values.getStringSet("hidden:$budgetId", null).orEmpty().toSet()

    fun setHidden(budgetId: String, payeeId: String, hidden: Boolean) {
        val payees = hiddenPayees(budgetId)
        values.edit { putStringSet("hidden:$budgetId", if (hidden) payees + payeeId else payees - payeeId) }
    }

    /** The [Subscription.changeKeys] already notified about, or null before the first look at this budget. */
    internal fun reported(budgetId: String): Set<String>? = values.getStringSet("reported:$budgetId", null)?.toSet()

    internal fun setReported(budgetId: String, keys: Set<String>) = values.edit { putStringSet("reported:$budgetId", keys) }

    /** Turning notifications off and on again starts over, so changes from the time in between aren't sent at once. */
    internal fun forgetReported() = values.edit {
        values.all.keys.filter { it.startsWith("reported:") }.forEach(::remove)
    }

    companion object {
        const val NAME = "subscription_watch"
        private const val NOTIFY = "notify"
    }
}
