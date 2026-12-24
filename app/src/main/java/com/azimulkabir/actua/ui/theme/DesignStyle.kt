package com.azimulkabir.actua.ui.theme

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.azimulkabir.actua.data.preferences.DisplayPreferences

/**
 * Which generation of Actua's design is drawn. [Expressive] is the Material 3 Expressive look; [Classic] is the
 * design before it, kept only while Expressive rolls out and then removed (#2255). It is independent of the
 * permanent [LayoutStyle]: both designs draw Card and Flat.
 */
enum class DesignStyle(val stored: String) {
    Classic("classic"),
    Expressive("expressive");

    companion object {
        /** The saved design; anything unknown or missing is [Classic] until Expressive becomes the default. */
        fun fromStored(value: String?): DesignStyle = entries.firstOrNull { it.stored == value } ?: Classic
    }
}

/** The design in effect, provided by [ActuaTheme]. Screens outside the main activity keep [DesignStyle.Classic]. */
val LocalDesignStyle = staticCompositionLocalOf { DesignStyle.Classic }

/** Reads and changes the saved [DesignStyle]; null where the preference can't change (tests, other activities). */
val LocalDesignStyleState = staticCompositionLocalOf<DesignStyleState?> { null }

/** The saved [DesignStyle] as Compose state, so a change applies at once without recreating the activity. */
class DesignStyleState(context: Context) {
    private val preferences = DisplayPreferences(context.applicationContext)

    var style by mutableStateOf(preferences.designStyle)
        private set

    fun update(style: DesignStyle) {
        preferences.designStyle = style
        this.style = style
    }
}

/** Whether the Material 3 Expressive design is drawn. */
@Composable
fun isExpressive(): Boolean = LocalDesignStyle.current == DesignStyle.Expressive
