package com.azimulkabir.actua.ui.transactions

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.azimulkabir.actua.R
import com.azimulkabir.actua.model.PickerChoices
import com.azimulkabir.actua.model.Transaction
import org.junit.Rule
import org.junit.Test

/** #2446: the payee chip narrows All accounts and a single account to one payee, whatever else shares its name. */
class PayeeFilterTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val strings get() = compose.activity

    private fun show(accountName: String?, payeeName: String? = null) = compose.setContent {
        MaterialTheme {
            TransactionsScreen(
                accountName = accountName,
                payeeName = payeeName,
                onBack = {},
                onEdit = {},
                showRefFilters = true,
                transactions = listOf(
                    Transaction("1", "20260105", "Shell", "Fuel", "Checking", -40, true, notes = "tank", payeeId = "shell"),
                    Transaction("2", "20260104", "Garage", "Fuel", "Checking", -90, true, notes = "Shell card", payeeId = "garage"),
                ),
                payeeChoices = PickerChoices.payees(listOf("garage" to "Garage", "shell" to "Shell")),
            )
        }
    }

    private fun pickShellAndClear() {
        val payee = strings.getString(R.string.transaction_payee)
        compose.onNodeWithText("Shell card", substring = true).assertExists()
        compose.onNodeWithText(payee).performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performTextInput("she")
        compose.onNode(hasText("Shell") and hasAnyAncestor(isDialog())).performClick()

        compose.onNodeWithText("Shell card", substring = true).assertDoesNotExist()
        compose.onNodeWithText("tank", substring = true).assertExists()

        compose.onNodeWithContentDescription(strings.getString(R.string.transactions_filter_clear_named, payee))
            .performScrollTo().performClick()
        compose.onNodeWithText("Shell card", substring = true).assertExists()
    }

    @Test
    fun narrowsAllAccounts() {
        show(accountName = null)
        pickShellAndClear()
    }

    @Test
    fun narrowsASingleAccount() {
        show(accountName = "Checking")
        pickShellAndClear()
    }

    @Test
    fun aListOpenedForOnePayeeHasNoPayeeChip() {
        show(accountName = null, payeeName = "Shell")
        compose.onNodeWithText(strings.getString(R.string.transactions_filter_category)).assertExists()
        compose.onNodeWithText(strings.getString(R.string.transaction_payee)).assertDoesNotExist()
    }
}
