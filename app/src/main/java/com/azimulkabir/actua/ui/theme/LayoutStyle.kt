package com.azimulkabir.actua.ui.theme

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import com.azimulkabir.actua.data.preferences.DisplayPreferences

/**
 * The app-wide presentation of grouped content. [Card] draws rounded, inset section containers;
 * [Flat] draws full-width bands and continuous divided rows, as the edge-to-edge Budget table does.
 */
enum class LayoutStyle(val stored: String) {
    Card("card"),
    Flat("flat");

    companion object {
        /** The saved style; anything unknown or missing is [Card], so existing installs keep their look. */
        fun fromStored(value: String?): LayoutStyle = entries.firstOrNull { it.stored == value } ?: Card
    }
}

/** The layout style in effect. Screens outside the main activity keep the default [LayoutStyle.Card]. */
val LocalLayoutStyle = compositionLocalOf { LayoutStyle.Card }

/** Reads and changes the saved [LayoutStyle]; null where the preference can't change (tests, other activities). */
val LocalLayoutStyleState = staticCompositionLocalOf<LayoutStyleState?> { null }

/** The saved [LayoutStyle] as Compose state, so a change applies at once without recreating the activity. */
class LayoutStyleState(context: Context) {
    private val preferences = DisplayPreferences(context.applicationContext)

    var style by mutableStateOf(preferences.layoutStyle)
        private set

    fun update(style: LayoutStyle) {
        preferences.layoutStyle = style
        this.style = style
    }
}

/** Whether grouped content is drawn [LayoutStyle.Flat]. */
@Composable
fun isFlatLayout(): Boolean = LocalLayoutStyle.current == LayoutStyle.Flat

/**
 * The screen margins around a card in [LayoutStyle.Card]; none in [LayoutStyle.Flat], where the
 * card becomes a full-width band. Use in place of `padding(horizontal = Spacing.screenHorizontal)`.
 */
@Composable
fun Modifier.cardInset(): Modifier = if (isFlatLayout()) this else padding(horizontal = Spacing.screenHorizontal)
