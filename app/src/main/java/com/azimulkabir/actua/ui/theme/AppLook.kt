package com.azimulkabir.actua.ui.theme

import android.content.Context
import com.azimulkabir.actua.billing.supporterPerksAvailable
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.data.preferences.SupporterPerks

/** The app colors a supporter can choose. The defaults are what everyone else sees. */
data class AppLook(
    val accent: AccentPalette = AccentPalette.Violet,
    val customAccent: Int? = null,
    val catppuccin: CatppuccinTheme? = null,
) {
    /**
     * This stored look as it is drawn: only for a supporter, else the default. The stored choice is never changed
     * when support lapses, so it shows again as soon as the status returns.
     */
    fun appliedFor(perksAvailable: Boolean, isSupporter: Boolean): AppLook =
        if (perksAvailable && isSupporter) this else AppLook()

    companion object {
        /** The look to draw now, from the stored choices and the cached supporter status. */
        fun applied(context: Context): AppLook {
            val display = DisplayPreferences(context)
            return AppLook(display.accent, display.customAccentColor, display.catppuccinTheme())
                .appliedFor(supporterPerksAvailable(), SupporterPerks(context).isSupporter)
        }

        /** Calls [onChange] whenever [applied] may have changed. Returns how to stop; keep it while observing. */
        fun observe(context: Context, onChange: () -> Unit): () -> Unit {
            val stopColors = DisplayPreferences(context).observeAccentSource(onChange)
            val stopStatus = SupporterPerks(context).observe(onChange)
            return {
                stopColors()
                stopStatus()
            }
        }
    }
}
