package com.azimulkabir.actua.data.rules

import com.azimulkabir.actua.data.budget.model.ActualAccount
import com.azimulkabir.actua.data.budget.model.ActualAccountGroup
import com.azimulkabir.actua.data.budget.model.ActualAccountType
import com.azimulkabir.actua.data.budget.model.ActualTransaction
import com.azimulkabir.actua.data.reports.SavedReportEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Actual 27.1.0's `account_group` field and `hasNoneOfTags` operator (#2507). */
class AccountGroupAndTagConditionsTest {
    private val context = RuleContext(
        accountNames = mapOf("checking" to "Checking", "shop" to "Shop till", "cash" to "Cash"),
        accountGroupIds = mapOf("checking" to "g-home", "shop" to "g-work"),
        accountGroupNames = mapOf("g-home" to "Household", "g-work" to "Business"),
    )

    private fun transaction(account: String = "checking", notes: String? = null, parentNotes: String? = null, isParent: Boolean = false) =
        ActualTransaction(
            "t", account, 20270102, -100, null, null, null, null, notes, false, false, null, isParent,
            if (parentNotes == null) null else "parent", false, null, null, null, null, parentNotes = parentNotes,
        )

    private fun rule(condition: Rule.Condition, id: String = "r", action: Rule.Action = MARK) =
        Rule(id, Rule.Stage.DEFAULT, Rule.ConditionsOp.AND, listOf(condition), listOf(action))

    private fun fires(condition: Rule.Condition, transaction: ActualTransaction) =
        RulesEngine.apply(transaction, listOf(rule(condition)), context).transaction.cleared

    private fun filters(condition: Rule.Condition, transaction: ActualTransaction) =
        RulesEngine.matches(transaction, listOf(condition), context = context)

    private fun group(op: String, vararg values: String) = Rule.Condition(
        op, "account_group",
        if (op in setOf("oneOf", "notOneOf")) RuleValue.ListValue(values.map { RuleValue.Text(it) }) else RuleValue.Text(values.single()),
    )

    private fun noneOf(tags: String) = Rule.Condition("hasNoneOfTags", "notes", RuleValue.Text(tags))

    @Test fun `account group compares the group of the account`() {
        for (test in listOf(::fires, ::filters)) {
            assertEquals(listOf(true, false, false), ACCOUNTS.map { test(group("is", "g-home"), transaction(it)) })
            assertEquals(listOf(false, true, true), ACCOUNTS.map { test(group("isNot", "g-home"), transaction(it)) })
            assertEquals(listOf(true, false, false), ACCOUNTS.map { test(group("oneOf", "g-home", "other"), transaction(it)) })
        }
        // An account without a group is "not one of" in a filter, but never in a rule run, as in Actual.
        assertEquals(listOf(false, true, false), ACCOUNTS.map { fires(group("notOneOf", "g-home"), transaction(it)) })
        assertEquals(listOf(false, true, true), ACCOUNTS.map { filters(group("notOneOf", "g-home"), transaction(it)) })
    }

    /** #2514 */
    @Test fun `not one of keeps transactions without a value in filters`() {
        fun notOneOf(field: String, vararg values: String) =
            Rule.Condition("notOneOf", field, RuleValue.ListValue(values.map { RuleValue.Text(it) }))
        for (field in listOf("payee", "category")) {
            fun with(id: String?) = transaction().copy(payeeId = id, categoryId = id)
            assertTrue(field, filters(notOneOf(field, "a", "b"), with(null)))
            assertTrue(field, filters(notOneOf(field, "a", "b"), with("c")))
            assertFalse(field, filters(notOneOf(field, "a", "b"), with("b")))
            assertFalse("$field, nothing picked", filters(notOneOf(field), with("c")))
            assertFalse("$field in a rule run", fires(notOneOf(field, "a", "b"), with(null)))
        }
    }

    @Test fun `text operators use the group id in rules and its name in filters`() {
        assertEquals(listOf(true, false, false), ACCOUNTS.map { fires(group("contains", "home"), transaction(it)) })
        assertEquals(listOf(false, true, false), ACCOUNTS.map { fires(group("doesNotContain", "home"), transaction(it)) })
        assertEquals(listOf(true, false, false), ACCOUNTS.map { filters(group("contains", "house"), transaction(it)) })
        assertEquals(listOf(false, true, true), ACCOUNTS.map { filters(group("doesNotContain", "house"), transaction(it)) })
        assertEquals(listOf(false, true, false), ACCOUNTS.map { filters(group("matches", "^bus"), transaction(it)) })
    }

    @Test fun `account group follows an account an earlier rule set`() {
        val move = rule(Rule.Condition("contains", "notes", RuleValue.Text("till")), "a-move",
            Rule.Action("set", "account", RuleValue.Text("shop"))).copy(stage = Rule.Stage.PRE)
        val result = RulesEngine.apply(transaction(notes = "till"), listOf(move, rule(group("is", "g-work"))), context)
        assertEquals("shop", result.transaction.accountId)
        assertTrue(result.transaction.cleared)
    }

    @Test fun `a rule condition on an unknown field never matches`() {
        for (op in listOf("is", "isNot", "contains", "doesNotContain")) {
            assertFalse(op, fires(Rule.Condition(op, "from_a_newer_actual", RuleValue.Text("x")), transaction()))
        }
        assertFalse(fires(Rule.Condition("is", "from_a_newer_actual", RuleValue.Text("")), transaction()))
    }

    @Test fun `has none of tags matches notes without any of them`() {
        for (test in listOf(::fires, ::filters)) {
            assertTrue(test(noneOf("#food #fun"), transaction(notes = "x #foodie ##fun")))
            assertTrue(test(noneOf("#food"), transaction(notes = null)))
            assertFalse(test(noneOf("#food #fun"), transaction(notes = "x #fun")))
            // No tags in the condition: nothing matches, as in Actual.
            assertFalse(test(noneOf("#"), transaction(notes = "x")))
        }
        assertFalse("rules ignore case", fires(noneOf("#food"), transaction(notes = "#Food")))
        assertTrue("filters don't", filters(noneOf("#food"), transaction(notes = "#Food")))
    }

    @Test fun `has none of tags filters split lines by their own and their parent's note`() {
        assertFalse(filters(noneOf("#food"), transaction(notes = "line", parentNotes = "week #food")))
        assertFalse(filters(noneOf("#food"), transaction(notes = "line #food", parentNotes = "week")))
        assertTrue(filters(noneOf("#food"), transaction(notes = null, parentNotes = "week")))
        assertFalse("the parent row itself", filters(noneOf("#food"), transaction(isParent = true)))
        assertTrue("a rule reads only the note it has", fires(noneOf("#food"), transaction(notes = "line", parentNotes = "week #food")))
    }

    @Test fun `saved reports know the account groups`() {
        val accounts = listOf(
            ActualAccount("checking", "Checking", ActualAccountType.CHECKING, false, false, 1.0, 0, groupId = "g-home"),
            ActualAccount("cash", "Cash", ActualAccountType.CHECKING, false, false, 2.0, 0),
        )
        val shared = SavedReportEngine.Shared(
            emptyList(), accounts, emptyList(), accountGroups = listOf(ActualAccountGroup("g-home", "Household", 1.0)),
        )
        assertEquals(mapOf("checking" to "g-home"), shared.context.accountGroupIds)
        assertEquals(mapOf("g-home" to "Household"), shared.context.accountGroupNames)
    }

    @Test fun `both conditions are offered and saved back unchanged`() {
        assertTrue("hasNoneOfTags" in RuleSchema.validOps("notes"))
        assertFalse("hasNoneOfTags" in RuleSchema.validOps("imported_payee"))
        assertFalse("onBudget" in RuleSchema.validOps("account_group"))
        assertFalse("account_group" in RuleEditorData().conditionFields("notes"))
        assertTrue("account_group" in RuleEditorData().conditionFields("account_group"))
        assertTrue("account_group" in RuleEditorData(accountGroups = listOf(RuleChoice("g-home", "Household"))).conditionFields("notes"))

        val json = """[{"op":"isNot","field":"account_group","value":"g-home","type":"id"},""" +
            """{"op":"hasNoneOfTags","field":"notes","value":"#food","type":"string"}]"""
        val parsed = Rule.parse("r", null, "and", json, "[]")
        val saved = Rule.parse("r", null, "and", parsed.conditionsJson, "[]")
        assertEquals(listOf(group("isNot", "g-home"), noneOf("#food")), saved.conditions)
    }

    private companion object {
        val ACCOUNTS = listOf("checking", "shop", "cash")
        val MARK = Rule.Action("set", "cleared", RuleValue.Flag(true))
    }
}
