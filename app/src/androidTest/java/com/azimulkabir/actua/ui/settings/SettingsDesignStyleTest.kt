package com.azimulkabir.actua.ui.settings

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.ui.theme.ActuaTheme
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.DesignStyleState
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyleState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** #2229: the temporary "Try the new design" switch on Manage → Appearance. */
@RunWith(AndroidJUnit4::class)
class SettingsDesignStyleTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val activity get() = composeRule.activity

    @Before @After fun clearPreferences() {
        activity.getSharedPreferences("display_preferences", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun switchTurnsTheExpressiveThemeOnAndOffImmediately() {
        val state = DesignStyleState(activity)
        var drawn: DesignStyle? = null
        var motion: MotionScheme? = null
        composeRule.setContent {
            ActuaTheme(design = state.style) {
                drawn = LocalDesignStyle.current
                motion = MaterialTheme.motionScheme
                CompositionLocalProvider(LocalDesignStyleState provides state) { SettingsScreen() }
            }
        }

        composeRule.onNodeWithText(activity.getString(R.string.settings_appearance)).performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(DesignStyle.Classic, drawn)
        assertEquals(MotionScheme.standard(), motion)

        composeRule.onNodeWithText(activity.getString(R.string.settings_new_design)).performClick()

        composeRule.runOnIdle {
            assertEquals(DesignStyle.Expressive, drawn)
            assertEquals(MotionScheme.expressive(), motion)
            assertEquals(DesignStyle.Expressive, DisplayPreferences(activity).designStyle)
        }

        // Still on Appearance after the switch, so it can be turned off again.
        composeRule.onNodeWithText(activity.getString(R.string.settings_new_design)).performClick()

        composeRule.runOnIdle {
            assertEquals(DesignStyle.Classic, drawn)
            assertEquals(DesignStyle.Classic, DisplayPreferences(activity).designStyle)
        }
    }
}
