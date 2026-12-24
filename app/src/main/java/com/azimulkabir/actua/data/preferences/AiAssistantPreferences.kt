package com.azimulkabir.actua.data.preferences

import android.content.Context
import androidx.core.content.edit

/**
 * The one on/off switch for the AI assistant on this device. While it is off, its settings page shows
 * only the switch and no AI feature appears in the app; the saved provider and key stay as they are.
 *
 * A new install starts with it off. An app updated from a version without this switch keeps what it
 * had: a saved setup stays on or off as it was, and without one the page still shows the setup form.
 */
class AiAssistantPreferences(
    context: Context,
    private val isFreshInstall: () -> Boolean = WhatsNewPreferences(context)::isFreshInstall,
) {
    private val preferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val setup by lazy {
        context.applicationContext.getSharedPreferences(SETUP_PREFERENCES_NAME, Context.MODE_PRIVATE)
    }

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
        if (preferences.contains(ENABLED)) return
        enabled = if (setup.contains(SETUP_CONFIG)) setup.getBoolean(SETUP_ENABLED, false) else !isFreshInstall()
    }

    companion object {
        internal const val PREFERENCES_NAME = "ai_assistant"
        internal const val ENABLED = "enabled"

        /** Where CredentialStore keeps the provider and key, and the on/off flag versions before this switch used. */
        internal const val SETUP_PREFERENCES_NAME = "receipt_ai"
        internal const val SETUP_CONFIG = "receipt_ai_config"
        internal const val SETUP_ENABLED = "receipt_ai_enabled"
    }
}
