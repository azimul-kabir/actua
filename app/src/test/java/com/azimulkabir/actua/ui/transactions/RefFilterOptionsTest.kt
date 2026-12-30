package com.azimulkabir.actua.ui.transactions

import com.azimulkabir.actua.model.PickerChoice
import com.azimulkabir.actua.model.PickerChoices
import org.junit.Assert.assertEquals
import org.junit.Test

/** What the category, account and payee filter pickers list (#2446). */
class RefFilterOptionsTest {
    private fun ids(choices: PickerChoices, selected: String? = null, query: String = "") =
        refFilterOptions(choices, selected, query).map { it.id }

    @Test fun search_narrows_by_name_ignoring_case_and_outer_spaces() {
        val payees = PickerChoices.payees(listOf("a" to "Coffee World", "b" to "Landlord", "c" to "World Travel"))
        assertEquals(listOf("a", "b", "c"), ids(payees))
        assertEquals(listOf("a", "c"), ids(payees, query = " world "))
        assertEquals(emptyList<String>(), ids(payees, query = "shell"))
    }

    @Test fun payees_sharing_a_name_stay_apart() {
        val payees = PickerChoices.payees(listOf("a" to "Shop", "b" to "Shop"))
        assertEquals(listOf("Shop (1)", "Shop (2)"), payees.labels)
        assertEquals(listOf("a", "b"), ids(payees, query = "shop"))
    }

    @Test fun a_hidden_row_is_listed_only_while_it_is_picked() {
        val choices = PickerChoices(listOf(PickerChoice("a", "Food", "Food"), PickerChoice("b", "Old", "Old", offered = false)))
        assertEquals(listOf("a"), ids(choices))
        assertEquals(listOf("a", "b"), ids(choices, selected = "b"))
    }
}
