package com.azimulkabir.actua.data.budget

import android.database.sqlite.SQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.YearMonth
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Budget follows month start day": what is counted in each month, from synthetic rows around Dec 25. */
class BudgetFollowsMonthStartTest {
    private val day25 = """{"day":25,"adjustment":"none","weekend":["sat","sun"]}"""

    @Test
    fun spendingIncomeAndBalancesFollowThePayPeriod() = withDatabase(follows = "true", monthStart = day25) { database ->
        val november = database.fetchBudgetMonth("2026-11")
        assertEquals(-300L, november.food().spentCents)
        assertEquals(100L, november.food().availableCents)

        val december = database.fetchBudgetMonth("2026-12")
        assertEquals(-300L, december.food().spentCents) // Dec 26 and Jan 10
        assertEquals(300L, december.food().availableCents) // 100 left from November
        assertEquals(5_000L, december.incomeCategories.single().receivedCents)
        assertEquals(4_100L, december.toBudgetCents) // income less both months' budgets
        assertEquals("2026-12-25", december.period!!.start.toString())
        assertEquals("2027-01-24", december.period!!.endInclusive.toString())

        assertEquals(-50L, database.fetchBudgetMonth("2027-01").food().spentCents)
        assertEquals(mapOf("2026-12" to -300L), database.categoryActivity("2026-12", "2026-12").mapValues { it.value.getValue("food") })
        assertEquals("2026-12", database.firstActivityMonth("fun", "2026-12"))
        assertEquals(YearMonth.of(2026, 12), database.budgetMonths().monthOf(java.time.LocalDate.of(2027, 1, 24)))
    }

    /** Off, never set, or on without a start day: Actual's calendar months. */
    @Test
    fun anythingElseKeepsCalendarMonths() {
        for ((follows, monthStart) in listOf("false" to day25, null to day25, "true" to null, "true" to "not json")) {
            withDatabase(follows, monthStart) { database ->
                assertTrue(database.budgetMonths().isCalendar)
                val december = database.fetchBudgetMonth("2026-12")
                assertNull(december.period)
                assertEquals(-500L, december.food().spentCents) // Dec 24 and Dec 26
                assertEquals(-150L, database.fetchBudgetMonth("2027-01").food().spentCents)
                assertNull(database.firstActivityMonth("fun", "2026-12"))
                assertEquals("2027-01", database.firstActivityMonth("fun", "2027-01"))
            }
        }
    }

    private fun com.azimulkabir.actua.data.budget.model.ActualBudgetMonth.food() = categories.single { it.categoryId == "food" }

    private fun withDatabase(follows: String?, monthStart: String?, block: (ActualBudgetDatabase) -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "follows-${UUID.randomUUID()}.sqlite")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE accounts (id TEXT PRIMARY KEY, name TEXT, type TEXT, offbudget INTEGER, closed INTEGER, tombstone INTEGER, sort_order REAL)")
            db.execSQL("CREATE TABLE category_groups (id TEXT PRIMARY KEY, name TEXT, is_income INTEGER, hidden INTEGER, tombstone INTEGER, sort_order REAL)")
            db.execSQL("CREATE TABLE categories (id TEXT PRIMARY KEY, name TEXT, cat_group TEXT, is_income INTEGER, hidden INTEGER, tombstone INTEGER, sort_order REAL)")
            db.execSQL("CREATE TABLE category_mapping (id TEXT PRIMARY KEY, transferId TEXT)")
            db.execSQL("CREATE TABLE payees (id TEXT PRIMARY KEY, name TEXT, transfer_acct TEXT, tombstone INTEGER)")
            db.execSQL("CREATE TABLE payee_mapping (id TEXT PRIMARY KEY, targetId TEXT)")
            db.execSQL("CREATE TABLE transactions (id TEXT PRIMARY KEY, isParent INTEGER, isChild INTEGER, acct TEXT, category TEXT, amount INTEGER, description TEXT, notes TEXT, date INTEGER, imported_description TEXT, transferred_id TEXT, cleared INTEGER, reconciled INTEGER, sort_order REAL, tombstone INTEGER, parent_id TEXT)")
            db.execSQL("CREATE TABLE zero_budgets (id TEXT PRIMARY KEY, month INTEGER, category TEXT, amount INTEGER, carryover INTEGER, goal INTEGER, long_goal INTEGER)")
            db.execSQL("CREATE TABLE zero_budget_months (id TEXT PRIMARY KEY, buffered INTEGER DEFAULT 0)")
            db.execSQL("CREATE TABLE preferences (id TEXT PRIMARY KEY, value TEXT)")
            db.execSQL("CREATE TABLE messages_clock (id INTEGER PRIMARY KEY, clock TEXT)")
            db.execSQL("CREATE TABLE messages_crdt (id INTEGER PRIMARY KEY, timestamp TEXT NOT NULL UNIQUE, dataset TEXT NOT NULL, row TEXT NOT NULL, `column` TEXT NOT NULL, value BLOB NOT NULL)")

            db.execSQL("INSERT INTO accounts VALUES ('checking','Checking','checking',0,0,0,1)")
            db.execSQL("INSERT INTO category_groups VALUES ('income','Income',1,0,0,1), ('daily','Daily',0,0,0,2)")
            db.execSQL("INSERT INTO categories VALUES ('salary','Salary','income',1,0,0,1), ('food','Food','daily',0,0,0,1), ('fun','Fun','daily',0,0,0,2)")
            db.execSQL("INSERT INTO category_mapping VALUES ('salary','salary'), ('food','food'), ('fun','fun')")
            for ((id, category, amount, date) in listOf(
                listOf("t1", "food", -300, 20261224), listOf("t2", "salary", 5_000, 20261225), listOf("t3", "food", -200, 20261226),
                listOf("t4", "food", -100, 20270110), listOf("t5", "food", -50, 20270125), listOf("t6", "fun", 0, 20270110),
            )) db.execSQL("INSERT INTO transactions VALUES (?,0,0,'checking',?,?,NULL,NULL,?,NULL,NULL,0,0,1.0,0,NULL)", arrayOf<Any?>(id, category, amount, date))
            db.execSQL("INSERT INTO zero_budgets VALUES ('b1',202611,'food',400,0,NULL,0), ('b2',202612,'food',500,0,NULL,0)")
            follows?.let { db.execSQL("INSERT INTO preferences VALUES ('actuali:setting:budgetFollowsMonthStart', ?)", arrayOf(it)) }
            monthStart?.let { db.execSQL("INSERT INTO preferences VALUES ('actuali:setting:monthStart', ?)", arrayOf(it)) }
        }
        try {
            ActualBudgetDatabase.open(file).use(block)
        } finally {
            file.delete()
        }
    }
}
