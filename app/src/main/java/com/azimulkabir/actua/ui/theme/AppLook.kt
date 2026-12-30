package com.azimulkabir.actua.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import com.azimulkabir.actua.billing.supporterPerksAvailable
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.data.preferences.SupporterPerks

/** The app colors and font a supporter can choose. The defaults are what everyone else sees. */
data class AppLook(
    val accent: AccentPalette = AccentPalette.Violet,
    val customAccent: Int? = null,
    /** A full theme in place of the accent's scheme, or null for Actua's own look. */
    val theme: FullTheme? = null,
    val font: AppFont = AppFont.System,
) {
    fun colorScheme(darkTheme: Boolean): ColorScheme =
        theme?.colorScheme(darkTheme) ?: accent.colorScheme(darkTheme, customAccent)

    /**
     * This stored look as it is drawn: only for a supporter, else the default. The stored choice is never changed
     * when support lapses, so it shows again as soon as the status returns.
     */
    fun appliedFor(perksAvailable: Boolean, isSupporter: Boolean): AppLook =
        if (perksAvailable && isSupporter) this else AppLook()

    companion object {
        /** The user's own look, from the stored choices and the cached supporter status. */
        fun own(context: Context): AppLook =
            DisplayPreferences(context).appLook().appliedFor(supporterPerksAvailable(), SupporterPerks(context).isSupporter)

        /** The look to draw now: the one being tried, else the user's [own]. */
        fun applied(context: Context): AppLook = LookTrial.running?.appLook() ?: own(context)

        /** Calls [onChange] whenever [own] may have changed. Returns how to stop; keep it while observing. */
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
