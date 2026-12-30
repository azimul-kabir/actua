package com.azimulkabir.actua.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.R
import com.azimulkabir.actua.ui.theme.ActuaTheme
import com.azimulkabir.actua.ui.theme.DesignStyle
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The search field on Manage in the Expressive design (#2242). */
@RunWith(AndroidJUnit4::class)
class ManageSearchScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun text(id: Int) = compose.activity.getString(id)
    private fun row(id: Int) = compose.onNodeWithText(text(id))
    private val field get() = compose.onNodeWithTag("manageSearch")

    @Test fun findsAPageAndOpensIt() {
        var opened = false
        compose.setContent {
            ActuaTheme(design = DesignStyle.Expressive) { SettingsScreen(onManagePayeesClick = { opened = true }) }
        }

        field.performTextInput(text(R.string.settings_payees))
        row(R.string.settings_about_actua).assertDoesNotExist()
        row(R.string.settings_payees_description).performScrollTo().performClick()

        compose.waitUntil(5_000) { opened }
        assertTrue(opened)
    }

    @Test fun findsASettingAndOpensThePageItIsOn() {
        compose.setContent { ActuaTheme(design = DesignStyle.Expressive) { SettingsScreen() } }

        // Not the whole name, or the text in the field would match as well.
        field.performTextInput(text(R.string.settings_number_format).dropLast(1))
        row(R.string.settings_number_format).performScrollTo().performClick()

        // The page itself: the field is gone, and the settings around the one found are there.
        compose.waitUntil(5_000) { compose.onAllNodesWithText(text(R.string.settings_decimal_places)).fetchSemanticsNodes().isNotEmpty() }
        field.assertDoesNotExist()
    }

    @Test fun clearingBringsTheWholeListBack() {
        compose.setContent { ActuaTheme(design = DesignStyle.Expressive) { SettingsScreen() } }

        field.performTextInput("zzzz")
        compose.onNodeWithText(compose.activity.getString(R.string.search_no_results, "zzzz")).assertExists()

        compose.onNodeWithContentDescription(text(R.string.widget_clear_search)).performClick()
        row(R.string.settings_about_actua).assertExists()
    }

    @Test fun backClearsTheSearchFirst() {
        compose.setContent { ActuaTheme(design = DesignStyle.Expressive) { SettingsScreen() } }

        field.performTextInput(text(R.string.settings_payees))
        row(R.string.settings_about_actua).assertDoesNotExist()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

        row(R.string.settings_about_actua).assertExists()
    }

    @Test fun classicHasNoField() {
        compose.setContent { ActuaTheme(design = DesignStyle.Classic) { SettingsScreen() } }
        field.assertDoesNotExist()
        row(R.string.settings_about_actua).assertExists()
    }
}
