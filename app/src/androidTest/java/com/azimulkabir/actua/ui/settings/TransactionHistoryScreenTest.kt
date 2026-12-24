package com.azimulkabir.actua.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.model.HistoryChange
import com.azimulkabir.actua.model.HistoryField
import com.azimulkabir.actua.model.HistoryKind
import com.azimulkabir.actua.model.HistoryValue
import com.azimulkabir.actua.model.TransactionHistoryEntry
import com.azimulkabir.actua.model.TransactionHistoryPage
import com.azimulkabir.actua.model.UndoBlock
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TransactionHistoryScreenTest {
    @get:Rule val compose = createComposeRule()

    private val deletion = TransactionHistoryEntry(
        "1", "a", HistoryKind.DELETED, 1_000, "Corner Shop", "Checking", "Groceries", -1250, 20260901,
    )
    private val edit = TransactionHistoryEntry(
        "2", "b", HistoryKind.EDITED, 2_000, "Bakery", "Checking", null, -500, 20260902,
        changes = listOf(HistoryChange(HistoryField.PAYEE, HistoryValue.Text("Cafe"), HistoryValue.Text("Bakery"))),
        undoBlock = UndoBlock.CHANGED_SINCE,
    )

    private fun show(page: TransactionHistoryPage, onUndo: (TransactionHistoryEntry) -> Unit = {}, onShowOlder: () -> Unit = {}) {
        compose.setContent {
            MaterialTheme {
                TransactionHistoryScreen(
                    page = page, deletedOnly = false, onDeletedOnlyChange = {}, hideDecimalPlaces = false,
                    onBack = {}, onUndo = onUndo, onShowOlder = onShowOlder,
                )
            }
        }
    }

    @Test fun aDeletedTransactionIsRestoredFromItsRow() {
        var restored: String? = null
        show(TransactionHistoryPage(listOf(edit, deletion), hasMore = false), onUndo = { restored = it.id })

        compose.onNodeWithText("All changes").assertIsSelected()
        compose.onNodeWithText("Corner Shop").assertExists()
        compose.onNodeWithText("Restore").performClick()

        assertEquals("1", restored)
    }

    @Test fun aStepChangedSinceExplainsWhyItCannotBeUndone() {
        show(TransactionHistoryPage(listOf(edit), hasMore = false))

        compose.onNodeWithText("Payee: Cafe → Bakery").assertExists()
        compose.onNodeWithText("Bakery").performClick()

        compose.onNodeWithText("changed again later", substring = true).assertExists()
        compose.onAllNodesWithText("Undo change").assertCountEquals(0)
    }

    @Test fun olderChangesAreLoadedFromTheEndOfTheList() {
        var older = 0
        show(TransactionHistoryPage(listOf(deletion), hasMore = true), onShowOlder = { older++ })

        compose.onNodeWithText("Show older changes").performClick()

        assertEquals(1, older)
    }
}
