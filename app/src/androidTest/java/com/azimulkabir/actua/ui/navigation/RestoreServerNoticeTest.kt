package com.azimulkabir.actua.ui.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RestoreServerNoticeTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun theRestoreScreenPointsToTheServerSignIn() {
        var connects = 0
        compose.setContent {
            MaterialTheme {
                NoBudgetScreen(onConnect = { connects++ }, onBudgetInstalled = {}, restoreOnly = true)
            }
        }

        compose.onNodeWithText(context.getString(R.string.onboarding_restore_server_note))
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.onboarding_connect_server)).performScrollTo().performClick()

        compose.runOnIdle { assertEquals(1, connects) }
    }

    @Test
    fun aRestoredBudgetOpensAfterTheNoticeIsRead() {
        var continued = 0
        compose.setContent { MaterialTheme { RestoredBudgetDialog(onContinue = { continued++ }) } }

        compose.onNodeWithText(context.getString(R.string.onboarding_restored_title)).assertIsDisplayed()
        compose.onNodeWithText(
            context.getString(
                R.string.onboarding_restored_message,
                context.getString(R.string.navigation_manage),
                context.getString(R.string.settings_connection_data),
            ),
        ).assertExists()
        compose.onNodeWithText(context.getString(R.string.onboarding_continue)).performClick()

        compose.runOnIdle { assertEquals(1, continued) }
    }
}
