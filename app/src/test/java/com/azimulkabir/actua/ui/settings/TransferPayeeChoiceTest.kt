package com.azimulkabir.actua.ui.settings

import com.azimulkabir.actua.data.importing.ImportCandidate
import com.azimulkabir.actua.model.Account
import org.junit.Assert.assertEquals
import org.junit.Test

class TransferPayeeChoiceTest {
    private val accounts = listOf(Account("Savings", 0, "Savings", id = "s"), Account("Visa", 0, "Credit", id = "v"))
    private fun candidate(payee: String) = ImportCandidate(1, 20261221, payee, "", -1000)

    @Test fun aTransferChoiceBecomesTheAccountsTransferPayeeName() {
        assertEquals("Savings", candidate("Transfer: Savings").asTransferPayee(accounts).payee)
        assertEquals("Visa", candidate("Transfer: visa").asTransferPayee(accounts).payee)
    }

    @Test fun otherPayeesAndUnknownAccountsAreLeftAlone() {
        assertEquals("Coffee", candidate("Coffee").asTransferPayee(accounts).payee)
        assertEquals("Transfer: Gone", candidate("Transfer: Gone").asTransferPayee(accounts).payee)
    }
}
