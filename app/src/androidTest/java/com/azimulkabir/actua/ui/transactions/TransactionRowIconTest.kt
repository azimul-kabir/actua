package com.azimulkabir.actua.ui.transactions

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.ui.components.LocalCategoryEmojis
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The category's icon in a transaction row (#2240). */
class TransactionRowIconTest {
    @get:Rule val compose = createComposeRule()

    private val transaction = Transaction(
        id = "demo", date = "20261205", payee = "Market", category = "Groceries", account = "Checking",
        amount = -15, cleared = false, categoryId = "groceries",
    )
    private var icons by mutableStateOf(emptyMap<String, String>())

    private fun show(design: DesignStyle) = compose.setContent {
        MaterialTheme {
            CompositionLocalProvider(LocalDesignStyle provides design, LocalCategoryEmojis provides icons) {
                TransactionRow(
                    transaction, hideDecimalPlaces = false, showDate = false, showAccount = false,
                    onClick = {}, onLongClick = {}, tagColors = emptyMap(),
                )
            }
        }
    }

    private fun nameLeft() = compose.onNodeWithText("Groceries", useUnmergedTree = true).getUnclippedBoundsInRoot().left

    @Test fun theIconTakesRoomBeforeTheName() {
        show(DesignStyle.Expressive)
        val without = nameLeft()
        compose.runOnIdle { icons = mapOf("groceries" to "lucide:shopping-cart") }
        assertTrue(nameLeft() > without)
    }

    @Test fun anotherCategorysIconIsNotUsed() {
        show(DesignStyle.Expressive)
        val without = nameLeft()
        compose.runOnIdle { icons = mapOf("dining" to "lucide:utensils") }
        assertEquals(without, nameLeft())
    }

    @Test fun classicShowsTheNameAlone() {
        show(DesignStyle.Classic)
        val without = nameLeft()
        compose.runOnIdle { icons = mapOf("groceries" to "lucide:shopping-cart") }
        assertEquals(without, nameLeft())
    }
}
