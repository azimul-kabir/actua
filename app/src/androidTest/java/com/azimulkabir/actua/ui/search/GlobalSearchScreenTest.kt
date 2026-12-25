package com.azimulkabir.actua.ui.search

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import com.azimulkabir.actua.data.search.SearchItem
import com.azimulkabir.actua.data.search.SearchKind
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GlobalSearchScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun databaseResultsAppearWithoutLoadedTransactionsAndQueryChangesDiscardOldResults() {
        val requests = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                GlobalSearchScreen(
                    transactions = emptyList(), items = emptyList(), onOpenItem = {},
                    searchTransactions = { query, _, _ ->
                        requests += query
                        listOf(Transaction(query, "20260908", "Parent for $query", "Split", "Checking", -10, false))
                    },
                    hideDecimalPlaces = false, onBack = {}, onTransactionEdit = {},
                    onTransactionDelete = {}, onTransactionClearedChange = { _, _ -> }, onTransactionUnlock = {},
                )
            }
        }
        compose.onNode(hasSetTextAction()).performTextInput("child-only")
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Parent for child-only").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Parent for child-only").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextReplacement("different")
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Parent for different").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Parent for child-only").assertDoesNotExist()
        compose.onNodeWithText("Parent for different").assertIsDisplayed()
        assertEquals(listOf("child-only", "different"), requests)
    }

    @Test
    fun expressiveFiltersResultsAndKeepsTheQueryWhenRecreated() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive) {
                MaterialTheme {
                    GlobalSearchScreen(
                        transactions = emptyList(), items = listOf(
                            SearchItem(SearchKind.PAYEE, "Shop"),
                            SearchItem(SearchKind.CATEGORY, "Shopping"), SearchItem(SearchKind.CATEGORY, "Shopping"),
                        ),
                        onOpenItem = {},
                        searchTransactions = { _, _, _ -> emptyList() },
                        hideDecimalPlaces = false, onBack = {}, onTransactionEdit = {},
                        onTransactionDelete = {}, onTransactionClearedChange = { _, _ -> }, onTransactionUnlock = {},
                    )
                }
            }
        }
        compose.onNode(hasSetTextAction()).performTextInput("shop")
        compose.onNodeWithText("Shop").assertIsDisplayed()
        compose.onAllNodesWithText("Shopping").assertCountEquals(2)

        // The chips scroll sideways, and one past the edge isn't there until it is scrolled to.
        compose.onNode(hasScrollToNodeAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange))
            .performScrollToNode(hasText("Payees") and hasClickAction())
        compose.onNode(hasText("Payees") and hasClickAction()).performClick()
        compose.onAllNodesWithText("Shopping").assertCountEquals(0)
        compose.onNodeWithText("Shop").assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()
        compose.onNode(hasSetTextAction()).assertTextContains("shop")
        compose.onAllNodesWithText("Shopping").assertCountEquals(0)
    }

    @Test
    fun aMatchingAccountComesBeforeItsTransactionsOnce() {
        val opened = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                GlobalSearchScreen(
                    transactions = emptyList(), items = listOf(SearchItem(SearchKind.ACCOUNT, "Savings")), onOpenItem = { opened += it.name },
                    searchTransactions = { _, _, _ ->
                        listOf(Transaction("t", "20260908", "Interest", "Income", "Savings", 10, false))
                    },
                    hideDecimalPlaces = false, onBack = {}, onTransactionEdit = {},
                    onTransactionDelete = {}, onTransactionClearedChange = { _, _ -> }, onTransactionUnlock = {},
                )
            }
        }
        compose.onNode(hasSetTextAction()).performTextInput("sav")
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Interest").fetchSemanticsNodes().isNotEmpty() }
        val account = compose.onNode(hasText("Savings") and hasClickAction() and !hasText("Interest"))
        val transaction = compose.onNodeWithText("Interest")
        assertTrue(account.getUnclippedBoundsInRoot().top < transaction.getUnclippedBoundsInRoot().top)
        account.performClick()
        assertEquals(listOf("Savings"), opened)
    }

    @Test
    fun schedulesTagsAndHiddenCategoriesAreListedAndOpen() {
        val opened = mutableListOf<SearchItem>()
        val rent = SearchItem(SearchKind.SCHEDULE, "Monthly rent", target = "schedule-id")
        compose.setContent {
            MaterialTheme {
                GlobalSearchScreen(
                    transactions = emptyList(), searchTransactions = { _, _, _ -> emptyList() },
                    items = listOf(
                        rent, SearchItem(SearchKind.TAG, "#rent", target = "rent"),
                        SearchItem(SearchKind.CATEGORY, "Old rent", detail = "Home", hidden = true),
                    ),
                    onOpenItem = { opened += it },
                    hideDecimalPlaces = false, onBack = {}, onTransactionEdit = {},
                    onTransactionDelete = {}, onTransactionClearedChange = { _, _ -> }, onTransactionUnlock = {},
                )
            }
        }
        compose.onNode(hasSetTextAction()).performTextInput("rent")
        compose.onNodeWithText("#rent").assertIsDisplayed()
        compose.onNodeWithText("Category · Home · Hidden").assertIsDisplayed()
        compose.onNodeWithText("Monthly rent").performClick()
        assertEquals(listOf(rent), opened)
    }

    @Test
    fun everyTypeSaysWhenNothingMatches() {
        compose.setContent {
            MaterialTheme {
                GlobalSearchScreen(
                    transactions = emptyList(), searchTransactions = { _, _, _ -> emptyList() },
                    items = listOf(SearchItem(SearchKind.ACCOUNT, "Savings")), onOpenItem = {},
                    hideDecimalPlaces = false, onBack = {}, onTransactionEdit = {},
                    onTransactionDelete = {}, onTransactionClearedChange = { _, _ -> }, onTransactionUnlock = {},
                )
            }
        }
        compose.onNode(hasSetTextAction()).performTextInput("sav")
        compose.waitUntil(5_000) { compose.onAllNodesWithText("No matching transactions").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("No results for “sav”").assertDoesNotExist()

        compose.onNode(hasScrollToNodeAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange))
            .performScrollToNode(hasText("Payees") and hasClickAction())
        compose.onNode(hasText("Payees") and hasClickAction()).performClick()
        compose.onNodeWithText("No results for “sav”").assertIsDisplayed()
        compose.onNodeWithText("Savings").assertDoesNotExist()
    }

    @Test
    fun aSearchIsRememberedOnceAResultIsOpenedAndCanBeRemoved() {
        var searches by mutableStateOf(listOf("coffee"))
        compose.setContent {
            MaterialTheme {
                GlobalSearchScreen(
                    transactions = emptyList(), searchTransactions = { _, _, _ -> emptyList() },
                    items = listOf(SearchItem(SearchKind.ACCOUNT, "Savings")), onOpenItem = {},
                    hideDecimalPlaces = false, onBack = {}, onTransactionEdit = {},
                    onTransactionDelete = {}, onTransactionClearedChange = { _, _ -> }, onTransactionUnlock = {},
                    recent = RecentSearchActions(
                        searches, add = { searches = listOf(it) + searches }, remove = { searches = searches - it },
                        clear = { searches = emptyList() },
                    ),
                )
            }
        }
        compose.onNodeWithText("coffee").performClick()
        compose.onNode(hasSetTextAction()).assertTextContains("coffee")
        compose.onNode(hasSetTextAction()).performTextReplacement("sav")
        compose.onNodeWithText("Savings").performClick()
        compose.runOnIdle { assertEquals(listOf("sav", "coffee"), searches) }

        compose.onNode(hasSetTextAction()).performTextReplacement("")
        compose.onNodeWithContentDescription("Remove “coffee” from recent searches").performClick()
        compose.runOnIdle { assertEquals(listOf("sav"), searches) }
        compose.onNodeWithText("Clear all").performClick()
        compose.onNodeWithText("Recent searches").assertDoesNotExist()
    }
}
