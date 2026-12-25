package com.azimulkabir.actua.data.search

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray

/**
 * The last Global Search searches that were used, newest first, scoped to the local budget ID. Device-local:
 * they never enter the budget, sync, backups or a transfer to another device, and go when the budget is removed.
 */
class RecentGlobalSearches(context: Context) {
    private val values = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun list(budgetId: String): List<String> = decode(values.getString(budgetId, null))

    fun save(budgetId: String, searches: List<String>) {
        values.edit { if (searches.isEmpty()) remove(budgetId) else putString(budgetId, JSONArray(searches).toString()) }
    }

    companion object {
        const val PREFERENCES_NAME = "recent_global_searches"
        private const val LIMIT = 8
        private const val MAX_LENGTH = 100

        /** [searches] with [query] first. The same search typed another way takes the older one's place. */
        fun added(searches: List<String>, query: String): List<String> {
            val text = query.trim()
            if (text.isEmpty() || text.length > MAX_LENGTH) return searches
            val folded = SearchText.foldWord(text)
            return (listOf(text) + searches.filterNot { SearchText.foldWord(it) == folded }).take(LIMIT)
        }

        /** An unreadable value counts as no searches. */
        internal fun decode(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                (0 until array.length()).map(array::optString).filter(String::isNotBlank).take(LIMIT)
            }.getOrDefault(emptyList())
        }
    }
}
