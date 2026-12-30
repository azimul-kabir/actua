package com.azimulkabir.actua.data

import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.data.budget.ActiveBudgetStore
import com.azimulkabir.actua.data.budget.BudgetFileManager
import com.azimulkabir.actua.data.insights.InsightsEngine
import com.azimulkabir.actua.data.insights.InsightsGroupBy
import com.azimulkabir.actua.data.insights.InsightsPeriod
import com.azimulkabir.actua.model.SplitLine
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.model.asTransferDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

/** Reports count a split's lines, so the list behind a figure shows them, and tapping one edits the split. */
class ActuaRepositoryReportSplitLinesTest {
    @Test
    fun aFigureListsItsSplitLinesAndEditingOneAddsNothing() = withRepository { repository ->
        assertTrue(repository.createAccount("Checking", offBudget = false, startingBalance = "0"))
        repository.saveTransaction(Transaction(
            id = "", date = LocalDate.now().toString(), payee = "Shop", category = "", account = "Checking",
            amount = -10, cleared = false, amountCents = -1_000,
            splits = listOf(
                SplitLine(category = "General", amountCents = 600, notes = "first", payee = "Shop"),
                SplitLine(category = "General", amountCents = 400, notes = "second", payee = "Shop"),
            ),
        ))

        fun spending() = InsightsEngine(repository.insightsData())
            .spending(InsightsPeriod.THIS_MONTH, InsightsGroupBy.CATEGORY).slices.single()
        val slice = spending()
        val lines = repository.reportTransactions(slice.transactionIds)
        assertEquals(1_000L, slice.cents)
        assertEquals(listOf(-600L, -400L), lines.map { it.amountCents }.sorted())

        val split = repository.editableReportTransaction(lines.first())!!
        assertEquals(-1_000L, split.amountCents)
        assertEquals(slice.transactionIds.toSet(), split.splits.map { it.childId }.toSet())

        repository.saveTransaction(split.copy(notes = "edited").asTransferDraft())
        assertEquals(1_000L, spending().cents)
        assertEquals(slice.transactionIds.toSet(), spending().transactionIds.toSet())
    }

    @Test
    fun anOrdinaryTransactionOpensAsItself() = withRepository { repository ->
        assertTrue(repository.createAccount("Checking", offBudget = false, startingBalance = "0"))
        val id = repository.saveTransaction(Transaction(
            id = "", date = LocalDate.now().toString(), payee = "Shop", category = "General", account = "Checking",
            amount = -5, cleared = false, amountCents = -500,
        ))!!
        val listed = repository.reportTransactions(listOf(id)).single()
        assertEquals(listed, repository.editableReportTransaction(listed))
    }

    /** The payee filter goes by these ids, so a split's lines carry their own payees (#2446). */
    @Test
    fun listedRowsAndSplitLinesCarryTheIdsThePayeeFilterOffers() = withRepository { repository ->
        assertTrue(repository.createAccount("Checking", offBudget = false, startingBalance = "0"))
        val plain = repository.saveTransaction(Transaction(
            id = "", date = LocalDate.now().toString(), payee = "Shop", category = "General", account = "Checking",
            amount = -5, cleared = false, amountCents = -500,
        ))!!
        val split = repository.saveTransaction(Transaction(
            id = "", date = LocalDate.now().toString(), payee = "", category = "", account = "Checking",
            amount = -10, cleared = false, amountCents = -1_000,
            splits = listOf(
                SplitLine(category = "General", amountCents = 600, payee = "Shop"),
                SplitLine(category = "General", amountCents = 400, payee = "Cafe"),
            ),
        ))!!
        val offered = repository.payeeChoices().choices.associate { it.name to it.id }
        val rows = repository.transactions().associateBy { it.id }
        assertEquals(offered.getValue("Shop"), rows.getValue(plain).payeeId)
        assertEquals(
            setOf(offered.getValue("Shop"), offered.getValue("Cafe")),
            rows.getValue(split).splits.map { it.payeeId }.toSet(),
        )
    }

    private fun withRepository(block: (ActuaRepository) -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val files = BudgetFileManager(context)
        val budget = files.createBudget("Report split lines ${UUID.randomUUID()}")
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
