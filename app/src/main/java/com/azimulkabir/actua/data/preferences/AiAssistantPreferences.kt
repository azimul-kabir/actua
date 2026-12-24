package com.azimulkabir.actua.data.preferences

import android.content.Context
import androidx.core.content.edit

/**
 * Whether the AI assistant is offered on this device at all. While it is off, its settings page shows
 * only the switch and no AI feature appears in the app; the saved provider and key stay as they are.
 *
 * A new install starts with it off. An app updated from a version without this switch starts with it
 * on, so nothing changes for people who already had the page.
 */
class AiAssistantPreferences(
    context: Context,
    private val isFreshInstall: () -> Boolean = WhatsNewPreferences(context)::isFreshInstall,
) {
    private val preferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    var enabled: Boolean
        get() {
            recordInitialChoice()
            return preferences.getBoolean(ENABLED, false)
        }
        set(value) = preferences.edit { putBoolean(ENABLED, value) }

    /**
     * Stores the starting value once. This runs at app start: a new install that is updated before
     * anyone opens the AI assistant page must still count as new.
     */
    fun recordInitialChoice() {
        if (!preferences.contains(ENABLED)) enabled = !isFreshInstall()
    }

    companion object {
        internal const val PREFERENCES_NAME = "ai_assistant"
        internal const val ENABLED = "enabled"
    }
}
