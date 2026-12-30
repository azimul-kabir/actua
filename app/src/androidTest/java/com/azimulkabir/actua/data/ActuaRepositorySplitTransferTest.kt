package com.azimulkabir.actua.data

import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.data.budget.ActiveBudgetStore
import com.azimulkabir.actua.data.budget.BudgetFileManager
import com.azimulkabir.actua.model.SplitLine
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.ui.accounts.AccountMonthlySummaryCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

/** A saved split's transfer lines load with their other account, so the monthly summary can tell which leave the budget. */
class ActuaRepositorySplitTransferTest {
    @Test
    fun splitTransferLinesLoadTheirAccountAndCountOnlyWhenTheyLeaveTheBudget() = withRepository { repository ->
        assertTrue(repository.createAccount("Checking", offBudget = false, startingBalance = "0"))
        assertTrue(repository.createAccount("Savings", offBudget = false, startingBalance = "0"))
        assertTrue(repository.createAccount("Loan", offBudget = true, startingBalance = "0"))
        repository.saveTransaction(Transaction(
            id = "", date = LocalDate.now().toString(), payee = "Bank", category = "", account = "Checking",
            amount = -10, cleared = false, amountCents = -1_000,
            splits = listOf(
                SplitLine(category = "General", amountCents = 600, payee = "Bank"),
                SplitLine(category = "General", amountCents = 300, payee = "Transfer: Loan"),
                SplitLine(amountCents = 100, payee = "Transfer: Savings"),
            ),
        ))

        val transactions = repository.transactions()
        val lines = transactions.single { it.splits.isNotEmpty() }.splits.associateBy { it.amountCents }
        assertEquals(false to null, lines.getValue(600).let { it.isTransfer to it.transferAccount })
        assertEquals(true to "Loan", lines.getValue(300).let { it.isTransfer to it.transferAccount })
        assertEquals(true to "Savings", lines.getValue(100).let { it.isTransfer to it.transferAccount })

        val summary = AccountMonthlySummaryCalculator.calculate(transactions, setOf("Loan"))
        assertEquals(0L, summary.incomeCents)
        assertEquals(900L, summary.expenseCents)
    }

    private fun withRepository(block: (ActuaRepository) -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val files = BudgetFileManager(context)
        val budget = files.createBudget("Split transfers ${UUID.randomUUID()}")
        val previousBudget = ActiveBudgetStore(context).budgetId
        try {
            ActiveBudgetStore(context).budgetId = budget.id
            val repository = ActuaRepository(context)
            try {
                block(repository)
            } finally {
                repository.close()
            }
        } finally {
            ActiveBudgetStore(context).budgetId = previousBudget
            runCatching { files.deleteBudget(budget.id) }
        }
    }
}
