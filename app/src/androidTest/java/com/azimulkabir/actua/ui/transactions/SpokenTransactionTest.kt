package com.azimulkabir.actua.ui.transactions

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.R
import com.azimulkabir.actua.model.Transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SpokenTransactionTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun whatWasSaidFillsInTheFormAndIsOnlySavedByTheUser() {
        var spoken by mutableStateOf<String?>("250 for lunch from bKash")
        var saved: Transaction? = null
        compose.setContent {
            MaterialTheme {
                AddTransactionScreen(
                    editing = null,
                    onBack = {},
                    onSave = { saved = it },
                    spokenText = spoken,
                    onSpokenTextRead = { spoken = null },
                    accountOptions = listOf("Checking", "bKash"),
                    categoryOptions = listOf("Lunch", "Rent"),
                )
            }
        }

        compose.waitUntil(10_000) { spoken == null }
        compose.onNodeWithText(compose.activity.getString(R.string.voice_heard, "250 for lunch from bKash")).assertExists()
        assertNull(saved)
        compose.onNodeWithContentDescription(compose.activity.getString(R.string.voice_heard_dismiss)).performScrollTo().performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.voice_heard, "250 for lunch from bKash")).assertDoesNotExist()

        compose.onNodeWithText(compose.activity.getString(R.string.action_save)).performClick()
        assertEquals(-25_000L, saved?.amountCents)
        assertEquals("bKash", saved?.account)
        assertEquals("Lunch", saved?.category)
        assertEquals("", saved?.notes.orEmpty())
    }
}
