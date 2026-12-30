package com.azimulkabir.actua.data.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RuleTransactionTypeTest {
    private fun setAmount(formula: String, vararg options: Pair<String, RuleValue>) = Rule.Action(
        "set", "amount", RuleValue.Null, mapOf("formula" to RuleValue.Text(formula)) + options,
    )

    @Test fun `each type reads back from its own action`() {
        RuleTransactionType.entries.forEach { assertEquals(it, RuleTransactionType.of(it.action())) }
    }

    @Test fun `reads the same formula written in Actual`() {
        assertEquals(RuleTransactionType.INCOME, RuleTransactionType.of(setAmount("= abs( amount )")))
        assertEquals(RuleTransactionType.EXPENSE, RuleTransactionType.of(setAmount("=-abs(AMOUNT)")))
    }

    @Test fun `other actions have no type`() {
        assertNull(RuleTransactionType.of(setAmount("=ABS(amount)*2")))
        assertNull(RuleTransactionType.of(setAmount("=ABS(amount)", "splitIndex" to RuleValue.Number(1.0))))
        assertNull(RuleTransactionType.of(Rule.Action("set", "amount", RuleValue.Number(500.0))))
        assertNull(RuleTransactionType.of(Rule.Action(
            "set", "notes", RuleValue.Null, mapOf("formula" to RuleValue.Text("=ABS(amount)")),
        )))
    }

    @Test fun `the engine gives the amount the type's sign`() {
        fun amountAfter(type: RuleTransactionType, cents: Long): Long {
            val rule = Rule("type", Rule.Stage.DEFAULT, Rule.ConditionsOp.AND,
                listOf(Rule.Condition("gte", "amount", RuleValue.Number(-1_000_000.0))), listOf(type.action()))
            return RulesEngine.apply(transaction(cents), listOf(rule)).transaction.amountCents
        }
        assertEquals(1999L, amountAfter(RuleTransactionType.INCOME, -1999))
        assertEquals(1999L, amountAfter(RuleTransactionType.INCOME, 1999))
        assertEquals(-1999L, amountAfter(RuleTransactionType.EXPENSE, 1999))
        assertEquals(-1999L, amountAfter(RuleTransactionType.EXPENSE, -1999))
    }

    private fun transaction(cents: Long) = com.azimulkabir.actua.data.budget.model.ActualTransaction(
        id = "t", accountId = "a", date = 20260913, amountCents = cents, payeeId = null, payeeName = null,
        categoryId = null, categoryName = null, notes = null, cleared = false, reconciled = false,
        transferId = null, isParent = false, parentId = null, tombstone = false, sortOrder = null,
        importedPayee = null, scheduleId = null, transferAccountId = null,
    )
}
