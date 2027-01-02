package com.azimulkabir.actua.data.rules

import com.azimulkabir.actua.data.budget.model.ActualTransaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Report filters on a split line's notes also read its parent's note, as in Actual 27.1.0 (#2513). */
class SplitNoteFilterTest {
    private fun transaction(notes: String?, parentNotes: String?) = ActualTransaction(
        "t", "checking", 20270102, -100, null, null, null, null, notes, false, false, null, false,
        if (parentNotes == null) null else "parent", false, null, null, null, null, parentNotes = parentNotes,
    )

    private fun filters(op: String, value: String, notes: String?, parentNotes: String? = null) =
        RulesEngine.matches(transaction(notes, parentNotes), listOf(Rule.Condition(op, "notes", RuleValue.Text(value))))

    @Test fun `a line matches what its own or its parent's note matches`() {
        for ((op, value) in listOf(
            "is" to "weekly #shop", "contains" to "WEEKLY", "matches" to "^Weekly", "hasTags" to "#shop", "hasAnyTag" to "#shop #fun",
        )) {
            assertTrue("$op parent", filters(op, value, "milk", "Weekly #shop"))
            assertTrue("$op own", filters(op, value, "Weekly #shop", "milk"))
            assertTrue("$op no parent", filters(op, value, "Weekly #shop"))
            assertFalse("$op neither", filters(op, value, "milk", "bread"))
            assertFalse("$op empty", filters(op, value, null))
        }
    }

    @Test fun `does not contain needs both notes to pass`() {
        assertFalse(filters("doesNotContain", "weekly", "milk", "Weekly"))
        assertFalse(filters("doesNotContain", "weekly", "Weekly", "milk"))
        assertTrue(filters("doesNotContain", "weekly", "milk", "bread"))
        assertTrue(filters("doesNotContain", "weekly", null))
    }

    @Test fun `has tags can find its tags in both notes`() {
        assertTrue(filters("hasTags", "#shop #fun", "a #fun", "b #shop"))
        assertFalse(filters("hasTags", "#shop #fun", "a #fun", "b"))
        assertFalse("filters are case-sensitive", filters("hasTags", "#shop", "a", "b #Shop"))
        // No tags in the condition: nothing matches, as in Actual.
        assertFalse(filters("hasTags", "#", "a"))
        assertFalse(filters("hasAnyTag", "#", "a"))
    }

    @Test fun `an empty note and is not only look at the line`() {
        assertTrue(filters("is", "", null, "Weekly"))
        assertFalse(filters("is", "", "milk", ""))
        assertTrue(filters("isNot", "weekly", "milk", "Weekly"))
    }

    @Test fun `a rule run reads only the note it has`() {
        val rule = Rule("r", Rule.Stage.DEFAULT, Rule.ConditionsOp.AND,
            listOf(Rule.Condition("contains", "notes", RuleValue.Text("weekly"))),
            listOf(Rule.Action("set", "cleared", RuleValue.Flag(true))))
        assertEquals(false, RulesEngine.apply(transaction("milk", "Weekly"), listOf(rule)).transaction.cleared)
    }
}
