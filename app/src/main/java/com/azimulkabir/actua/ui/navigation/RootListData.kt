package com.azimulkabir.actua.ui.navigation

import com.azimulkabir.actua.data.ActuaRepository
import com.azimulkabir.actua.model.Account
import com.azimulkabir.actua.model.CreditCardStatus
import com.azimulkabir.actua.model.LoanStatus
import com.azimulkabir.actua.model.LocalWrites
import com.azimulkabir.actua.model.PickerChoices

/** The account, payee, category, credit card and loan lists the root screen shares, loaded in one pass. */
internal data class RootListData(
    val budgetId: String?,
    val accounts: List<Account>,
    val hideReconciledAccountIds: Set<String>,
    val categoryChoices: PickerChoices,
    val payeeNames: List<String>,
    val payeeChoices: PickerChoices,
    val suggestedPayees: List<String>,
    val creditCards: List<CreditCardStatus>,
    val loans: List<LoanStatus>,
    val loanSnoozedMonths: Map<String, String>,
    /** Tells a change made here from one a sync brought. */
    val localWrites: LocalWrites = LocalWrites(),
) {
    companion object {
        /** What shows before the first load, and for a budget that has not loaded yet. */
        val Empty = RootListData(
            budgetId = null,
            accounts = emptyList(),
            hideReconciledAccountIds = emptySet(),
            categoryChoices = PickerChoices.EMPTY,
            payeeNames = emptyList(),
            payeeChoices = PickerChoices.EMPTY,
            suggestedPayees = emptyList(),
            creditCards = emptyList(),
            loans = emptyList(),
            loanSnoozedMonths = emptyMap(),
        )

        /** Blocking: call off the main thread. */
        fun load(repository: ActuaRepository): RootListData {
            val budgetId = repository.activeMetadata?.id
            val loans = repository.loans()
            return RootListData(
                budgetId = budgetId,
                accounts = repository.accounts(),
                hideReconciledAccountIds = repository.hideReconciledAccountIds(),
                categoryChoices = repository.categoryChoices(),
                payeeNames = repository.payeeNames(),
                payeeChoices = repository.payeeChoices(),
                suggestedPayees = repository.suggestedPayeeNames(),
                creditCards = repository.creditCards(),
                loans = loans,
                loanSnoozedMonths = repository.snoozedMonthsOf(loans),
                localWrites = repository.localWrites,
            )
        }
    }
}
