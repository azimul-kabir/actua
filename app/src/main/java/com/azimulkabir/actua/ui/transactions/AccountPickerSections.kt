package com.azimulkabir.actua.ui.transactions

import com.azimulkabir.actua.model.Account
import com.azimulkabir.actua.model.PickerChoices
import com.azimulkabir.actua.ui.accounts.chunkedByGroup

/**
 * Open [accounts] as headed picker sections, on budget first, each in the Accounts screen's order (account
 * groups, then the user's own order). Entries are the picker labels [choices] gives the accounts.
 */
internal fun accountPickerSections(
    accounts: List<Account>,
    choices: PickerChoices,
    onBudgetHeading: String,
    offBudgetHeading: String,
): List<Pair<String, List<String>>> {
    val (offBudget, onBudget) = accounts.filterNot { it.closed }.partition { it.offBudget }
    return listOf(onBudgetHeading to onBudget, offBudgetHeading to offBudget)
        .filter { (_, section) -> section.isNotEmpty() }
        .map { (heading, section) ->
            heading to section.chunkedByGroup().flatMap { it.accounts }.map { choices.labelOf(it.id, it.name) }
        }
}
