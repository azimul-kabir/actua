package com.azimulkabir.actua.ui.transactions

import com.azimulkabir.actua.model.Account
import com.azimulkabir.actua.model.PickerChoices
import org.junit.Assert.assertEquals
import org.junit.Test

/** #2320: accounts are picked in the Accounts screen's order, on budget first, not A–Z. */
class AccountPickerSectionsTest {
    private fun account(id: String, name: String, offBudget: Boolean = false, closed: Boolean = false,
        group: String? = null, groupOrder: Double = 0.0) = Account(
        name = name, balance = 0, type = "Checking", offBudget = offBudget, closed = closed, id = id,
        groupId = group, groupName = group, groupSortOrder = groupOrder,
    )

    private fun sections(accounts: List<Account>) = accountPickerSections(
        accounts, PickerChoices.accounts(accounts.filterNot { it.closed }.map { it.id to it.name }), "On", "Off",
    )

    @Test
    fun onBudgetAccountsComeFirstInTheirOwnOrder() {
        assertEquals(
            listOf("On" to listOf("Wallet", "Checking"), "Off" to listOf("Pension", "House")),
            sections(listOf(
                account("p", "Pension", offBudget = true), account("w", "Wallet"),
                account("h", "House", offBudget = true), account("c", "Checking"),
                account("x", "Old", closed = true),
            )),
        )
    }

    @Test
    fun accountGroupsKeepTheAccountsScreenOrder() {
        assertEquals(
            listOf("On" to listOf("Visa", "Checking", "Savings", "Wallet")),
            sections(listOf(
                account("w", "Wallet"), account("c", "Checking", group = "bank", groupOrder = 2.0),
                account("v", "Visa", group = "cards", groupOrder = 1.0),
                account("s", "Savings", group = "bank", groupOrder = 2.0),
            )),
        )
    }

    @Test
    fun sharedNamesUseTheirPickerLabels() {
        assertEquals(
            listOf("On" to listOf("Cash (2)"), "Off" to listOf("Cash (1)")),
            sections(listOf(account("a", "Cash", offBudget = true), account("b", "Cash"))),
        )
    }
}
