package com.azimulkabir.actua.ui.settings

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.AiAssistantPreferences
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class AiAssistantSwitchTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @After
    fun reset() {
        compose.activity.getSharedPreferences(AiAssistantPreferences.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun theSetupShowsOnlyWhileTheSwitchIsOn() {
        val assistant = AiAssistantPreferences(compose.activity)
        assistant.enabled = false
        compose.setContent {
            MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) { ReceiptAiSettings() } }
        }
        val connection = compose.activity.getString(R.string.receipt_ai_connection_title)
        val features = compose.activity.getString(R.string.receipt_ai_used_for)
        val switch = compose.activity.getString(R.string.receipt_ai_title)
        compose.onAllNodesWithText(connection).assertCountEquals(0)
        compose.onAllNodesWithText(features).assertCountEquals(0)

        compose.onNodeWithText(switch).performClick()
        compose.waitUntilAtLeastOneExists(hasText(connection), 10_000)
        compose.onNodeWithText(features).assertExists()
        assertTrue(assistant.enabled)

        compose.onNodeWithText(switch).performClick()
        compose.onAllNodesWithText(connection).assertCountEquals(0)
        assertFalse(assistant.enabled)
    }
}
