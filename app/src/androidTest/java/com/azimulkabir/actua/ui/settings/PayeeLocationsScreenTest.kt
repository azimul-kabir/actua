package com.azimulkabir.actua.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.data.PayeeLocationSummary
import com.azimulkabir.actua.data.location.Coordinates
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PayeeLocationsScreenTest {
    @get:Rule val compose = createComposeRule()

    private val locations = listOf(
        PayeeLocationSummary("loc-1", "payee-1", "Corner Shop", 51.5, -0.12, 0L),
        PayeeLocationSummary("loc-2", "payee-1", "Corner Shop", 51.6, -0.13, 0L),
    )

    @Test fun deletingOneLocationConfirmsFirst() {
        var deleted: String? = null
        compose.setContent {
            MaterialTheme {
                PayeeLocationsScreen(locations, writesSupported = true, onBack = {},
                    onDelete = { deleted = it }, onClearPayee = {}, onEdit = { _, _ -> }, onCopy = {})
            }
        }

        compose.onNodeWithText("Corner Shop").assertExists()
        compose.onAllNodesWithContentDescription("Delete location").onFirst().performClick()
        compose.onNodeWithText("Delete").performClick()

        assertEquals("loc-1", deleted)
    }

    @Test fun clearAllClearsThePayee() {
        var cleared: String? = null
        compose.setContent {
            MaterialTheme {
                PayeeLocationsScreen(locations, writesSupported = true, onBack = {},
                    onDelete = {}, onClearPayee = { cleared = it }, onEdit = { _, _ -> }, onCopy = {})
            }
        }

        compose.onNodeWithText("Clear all").performClick()
        compose.onNodeWithText("Delete").performClick()

        assertEquals("payee-1", cleared)
    }

    @Test fun tappingALocationCopiesItsCoordinatesEvenWhenReadOnly() {
        var copied: String? = null
        compose.setContent {
            MaterialTheme {
                PayeeLocationsScreen(locations, writesSupported = false, onBack = {},
                    onDelete = {}, onClearPayee = {}, onEdit = { _, _ -> }, onCopy = { copied = it })
            }
        }

        compose.onNodeWithText("51.60000, -0.13000").performClick()

        assertEquals("51.600000, -0.130000", copied)
    }

    @Test fun editingSavesOnlyChangedValidCoordinates() {
        var edited: Pair<String, Coordinates>? = null
        compose.setContent {
            MaterialTheme {
                PayeeLocationsScreen(locations, writesSupported = true, onBack = {}, onDelete = {}, onClearPayee = {},
                    onEdit = { id, coordinates -> edited = id to coordinates }, onCopy = {})
            }
        }

        compose.onAllNodesWithContentDescription("Edit location").onFirst().performClick()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextReplacement("91, 0")
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextReplacement("40.5, -74.25")
        compose.onNodeWithText("Save").assertIsEnabled().performClick()

        assertEquals("loc-1" to Coordinates(40.5, -74.25), edited)
    }
}
