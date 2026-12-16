package com.azimulkabir.actua.data.budget

import com.azimulkabir.actua.data.preferences.CategoryIcon
import org.json.JSONObject

/**
 * Category and account icons stored in Actual's synced `preferences` table, shared with Actuali
 * (see docs/ICON_SYNC.md). One row per item: `actuali:icon:category:<id>` or
 * `actuali:icon:account:<id>`, value `{"icon":"emoji:🏠"}`.
 */
internal object SyncedIcons {
    const val CATEGORY_PREFIX = "actuali:icon:category:"
    const val ACCOUNT_PREFIX = "actuali:icon:account:"
    private const val ICON_FIELD = "icon"

    /** The icon key in a row's [value], or null for a cleared, missing or unreadable one. */
    fun parse(value: String?): String? {
        val raw = value ?: return null
        val key = runCatching { JSONObject(raw).optString(ICON_FIELD, "") }.getOrNull().orEmpty()
        return key.takeIf { CategoryIcon.parse(it) != null }
    }

    /**
     * The row value after setting [iconKey] on [existing]. Fields this app doesn't know, such as
     * Actuali's `color`, are kept; clearing the last field clears the row.
     */
    fun encode(existing: String?, iconKey: String?): String? {
        val json = existing?.let { runCatching { JSONObject(it) }.getOrNull() } ?: JSONObject()
        if (iconKey == null) json.remove(ICON_FIELD) else json.put(ICON_FIELD, iconKey)
        return json.takeIf { it.length() > 0 }?.toString()
    }
}
