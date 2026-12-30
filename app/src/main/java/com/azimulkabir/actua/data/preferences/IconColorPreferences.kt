package com.azimulkabir.actua.data.preferences

import android.content.Context
import org.json.JSONObject

/**
 * The colors a supporter gave Lucide icons, by category or account ID within a budget. They stay on this device and
 * apart from the synced icon, so changing or syncing an icon, or losing the supporter status, never touches them.
 */
internal class IconColorPreferences(context: Context) {
    private val values = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun categories(budgetId: String): Map<String, String> = read(CATEGORY, budgetId)
    fun accounts(budgetId: String): Map<String, String> = read(ACCOUNT, budgetId)

    fun setCategory(budgetId: String, id: String, colorKey: String?) = write(CATEGORY, budgetId, id, colorKey)
    fun setAccount(budgetId: String, id: String, colorKey: String?) = write(ACCOUNT, budgetId, id, colorKey)

    private fun read(kind: String, budgetId: String): Map<String, String> {
        val json = json("${kind}_$budgetId")
        return json.keys().asSequence().associateWith { json.optString(it) }
    }

    private fun write(kind: String, budgetId: String, id: String, colorKey: String?) {
        val key = "${kind}_$budgetId"
        val colors = json(key)
        if (colorKey == null) colors.remove(id) else colors.put(id, colorKey)
        val editor = values.edit()
        if (colors.length() == 0) editor.remove(key) else editor.putString(key, colors.toString())
        editor.apply()
    }

    /** A value that isn't readable, such as one from an edited backup, counts as no colors. */
    private fun json(key: String): JSONObject =
        runCatching { JSONObject(values.getString(key, null) ?: "{}") }.getOrDefault(JSONObject())

    companion object {
        const val FILE = "icon_color_preferences"
        private const val CATEGORY = "category"
        private const val ACCOUNT = "account"
    }
}
