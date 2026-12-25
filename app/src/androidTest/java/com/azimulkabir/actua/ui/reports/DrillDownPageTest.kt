package com.azimulkabir.actua.ui.reports

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.R
import com.azimulkabir.actua.model.ReportCategory
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The transactions behind a report segment, in the new design. */
@RunWith(AndroidJUnit4::class)
class DrillDownPageTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val bakery = Transaction("t1", "2026-09-20", "Bakery", "Dining", "Checking", -500, false)
    private val rent = Transaction("t2", "2026-09-19", "Rent", "Home", "Checking", -90_000, false)

    private fun open(vararg transactions: Transaction, onOpenInTransactions: () -> Unit = {}) {
        val segment = ReportCategory(
            "September", transactions.sumOf { it.amountCents }, transactionIds = transactions.map { it.id },
        )
        compose.setContent {
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive) {
                MaterialTheme {
                    DrillDownSheet(
                        segment, "Calendar", hideDecimals = false, load = { transactions.toList() },
                        onOpenInTransactions = { _, _ -> onOpenInTransactions() }, onDismiss = {},
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    private fun top(text: String) = compose.onNodeWithText(text).getUnclippedBoundsInRoot().top

    @Test fun oneTransactionHasNothingToSearchOrSort() {
        var opened = false
        open(bakery) { opened = true }

        compose.onNodeWithText("Bakery").assertExists()
        compose.onNodeWithTag("drillDownSearchButton").assertDoesNotExist()
        compose.onNodeWithTag("drillDownSortButton").assertDoesNotExist()
        compose.onNodeWithTag("openInTransactionsButton").performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    @Test fun theSortMenuPutsTheLargestExpenseFirst() {
        open(bakery, rent)
        assertTrue("newest first", top("Bakery") < top("Rent"))

        compose.onNodeWithTag("drillDownSortButton").performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.report_transactions_largest)).performClick()

        assertTrue("largest first", top("Rent") < top("Bakery"))
    }

    @Test fun closingTheSearchShowsEverythingAgain() {
        open(bakery, rent)
        compose.onNodeWithTag("drillDownSearchField").assertDoesNotExist()

        compose.onNodeWithTag("drillDownSearchButton").performClick()
        compose.onNodeWithTag("drillDownSearchField").performTextInput("Bak")
        compose.onNodeWithText("Rent").assertDoesNotExist()

        compose.onNodeWithTag("drillDownSearchButton").performClick()
        // The keyboard can still cover the end of the list on a small screen, so scroll to the row.
        compose.onNodeWithTag("drillDownTransactionList").performScrollToNode(hasText("Rent"))
        compose.onNodeWithText("Rent").assertExists()
    }
}
