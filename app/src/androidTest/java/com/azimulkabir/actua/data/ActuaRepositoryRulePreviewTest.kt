package com.azimulkabir.actua.data

import android.database.sqlite.SQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.data.budget.ActiveBudgetStore
import com.azimulkabir.actua.data.budget.BudgetFileManager
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.model.Type
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActuaRepositoryRulePreviewTest {
    @Test fun rulesFillInTheCategoryBeforeAnAccountIsPicked() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val files = BudgetFileManager(context)
        val budget = files.createBudget("Rule Preview Test")
        val active = ActiveBudgetStore(context)
        val previous = active.budgetId
        try {
            SQLiteDatabase.openDatabase(files.databaseFile(budget.id).path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
                db.execSQL("""
                    INSERT INTO accounts (id, name, offbudget, closed, tombstone)
                    VALUES ('checking', 'Checking', 0, 0, 0), ('savings', 'Savings', 0, 0, 0)
                """.trimIndent())
                db.execSQL("INSERT INTO category_groups (id, name, hidden, tombstone) VALUES ('group', 'Essentials', 0, 0)")
                db.execSQL("""
                    INSERT INTO categories (id, name, cat_group, hidden, tombstone)
                    VALUES ('food', 'Test food', 'group', 0, 0), ('fun', 'Test fun', 'group', 0, 0)
                """.trimIndent())
                db.execSQL("INSERT INTO payees (id, name, tombstone) VALUES ('market', 'Fresh Market', 0)")
                fun rule(id: String, conditions: String, category: String) = db.execSQL(
                    "INSERT INTO rules (id, stage, conditions_op, conditions, actions, tombstone) VALUES (?, NULL, 'and', ?, ?, 0)",
                    arrayOf(id, conditions, """[{"op":"set","field":"category","value":"$category","type":"id"}]"""),
                )
                val payee = """{"op":"is","field":"description","value":"market","type":"id"}"""
                rule("any-account", "[$payee]", "food")
                rule("savings-only", """[$payee,{"op":"is","field":"acct","value":"savings","type":"id"}]""", "fun")
            }
            active.budgetId = budget.id
            val repository = ActuaRepository(context)
            try {
                val draft = Transaction(
                    id = "", date = "20261209", payee = "Fresh Market", category = "", account = "",
                    amountCents = -700, amount = -7, type = Type.EXPENSE, cleared = false,
                )
                val preview = repository.previewRules(draft)
                assertEquals("food", preview.categoryId)
                assertEquals("", preview.account)
                assertNull(preview.accountId)

                assertEquals("fun", repository.previewRules(draft.copy(account = "Savings", accountId = "savings")).categoryId)
                // An account that no longer exists still leaves the transaction alone.
                val unknown = draft.copy(account = "Gone", accountId = "gone")
                assertEquals(unknown, repository.previewRules(unknown))
            } finally {
                repository.close()
            }
        } finally {
            active.budgetId = previous
            files.deleteBudget(budget.id)
        }
    }
}
