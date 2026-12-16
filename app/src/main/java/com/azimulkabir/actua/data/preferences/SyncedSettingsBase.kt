package com.azimulkabir.actua.data.preferences

import android.content.Context
import org.json.JSONObject

/** The value each synced display setting had when this device last synced it, per budget. Device-bound. */
internal class SyncedSettingsBase(context: Context) {
    private val values = context.applicationContext.getSharedPreferences("synced_settings_base", Context.MODE_PRIVATE)

    fun load(budgetId: String): Map<String, String> {
        val json = runCatching { JSONObject(values.getString(budgetId, null) ?: "{}") }.getOrDefault(JSONObject())
        return json.keys().asSequence().associateWith { json.optString(it) }
    }

    fun save(budgetId: String, base: Map<String, String>) {
        values.edit().putString(budgetId, JSONObject(base).toString()).apply()
    }
}
