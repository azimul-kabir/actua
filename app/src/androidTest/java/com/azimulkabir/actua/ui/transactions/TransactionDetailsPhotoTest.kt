package com.azimulkabir.actua.ui.transactions

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.receipts.ReceiptPhoto
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.model.Type
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** #2321: a kept receipt photo is viewed from the transaction details, without opening the editor. */
class TransactionDetailsPhotoTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val strings get() = compose.activity
    private val title get() = strings.getString(R.string.receipt_photo_title)
    private val looked = mutableListOf<String>()
    private val removed = mutableListOf<String>()

    private fun show(id: String) {
        val access = ReceiptPhotoAccess(
            find = { looked += it; if (it == "with-photo") ReceiptPhoto.ofFile(File(strings.cacheDir, "missing.jpg")) else null },
            remove = { removed += it },
        )
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalReceiptPhotoAccess provides access) {
                    TransactionDetailsSheet(
                        transaction = Transaction(
                            id = id, date = "20260920", payee = "Cafe", category = "Dining", account = "Checking",
                            amountCents = -450, amount = -4, type = Type.EXPENSE, cleared = false,
                        ),
                        hideDecimalPlaces = false, onDismiss = {}, onEdit = {}, onDelete = {},
                    )
                }
            }
        }
        compose.waitUntil(5_000) { looked.isNotEmpty() }
        compose.waitForIdle()
    }

    @Test
    fun aKeptPhotoOpensAndCanBeRemoved() {
        show("with-photo")
        compose.onNodeWithText(title).performClick()
        compose.onNodeWithContentDescription(strings.getString(R.string.receipt_photo_close)).assertExists()

        compose.onNodeWithText(strings.getString(R.string.receipt_photo_remove)).performClick()
        compose.onNodeWithText(strings.getString(R.string.receipt_photo_remove_title)).assertExists()
        // The confirmation's button is the last of the two with this label.
        compose.onAllNodesWithText(strings.getString(R.string.receipt_photo_remove))[1].performClick()

        compose.waitUntil(5_000) { removed.isNotEmpty() }
        assertEquals(listOf("with-photo"), removed)
        compose.onAllNodesWithText(title).assertCountEquals(0)
    }

    @Test
    fun aTransactionWithoutAPhotoHasNoRow() {
        show("without-photo")
        compose.onNodeWithText(strings.getString(R.string.action_edit)).assertExists()
        compose.onAllNodesWithText(title).assertCountEquals(0)
    }
}
