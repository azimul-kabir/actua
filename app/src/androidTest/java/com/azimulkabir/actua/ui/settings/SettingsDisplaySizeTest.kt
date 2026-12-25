package com.azimulkabir.actua.ui.settings

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.data.preferences.DisplaySize
import com.azimulkabir.actua.ui.theme.ActuaTheme
import java.text.NumberFormat
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** #2375: Display size on Manage → Appearance. */
@RunWith(AndroidJUnit4::class)
class SettingsDisplaySizeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val activity get() = composeRule.activity

    @Before @After fun clearDisplaySize() {
        activity.getSharedPreferences("display_preferences", Context.MODE_PRIVATE).edit().remove("display_size").commit()
    }

    @Test
    fun pickingAnotherSizeSavesAndAppliesItAndPickingTheSameOneDoesNothing() {
        var applied = 0
        composeRule.setContent { ActuaTheme { DisplaySizeChoice(onApply = { applied++ }) } }

        pick(DisplaySize.Default)
        composeRule.runOnIdle { assertEquals(0, applied) }

        pick(DisplaySize.Smaller)
        composeRule.runOnIdle {
            assertEquals(1, applied)
            assertEquals(DisplaySize.Smaller, DisplayPreferences(activity).displaySize)
        }
    }

    private fun pick(size: DisplaySize) {
        val percent = NumberFormat.getPercentInstance(activity.resources.configuration.locales[0])
        composeRule.onNodeWithText(activity.getString(R.string.settings_display_size)).performClick()
        // The row shows the current size too, so look for it in the menu only.
        composeRule.onNode(hasText(percent.format(size.percent / 100.0)) and hasAnyAncestor(isPopup())).performClick()
    }
}
