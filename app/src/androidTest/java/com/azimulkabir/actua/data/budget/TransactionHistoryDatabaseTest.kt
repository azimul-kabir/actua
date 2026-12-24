package com.azimulkabir.actua.data.budget

import android.database.sqlite.SQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.data.sync.CrdtMessage
import com.azimulkabir.actua.data.sync.HlcTimestamp
import com.azimulkabir.actua.model.HistoryChange
import com.azimulkabir.actua.model.HistoryField
import com.azimulkabir.actua.model.HistoryKind
import com.azimulkabir.actua.model.HistoryUndoResult
import com.azimulkabir.actua.model.HistoryValue
import com.azimulkabir.actua.model.TransactionHistoryEntry
import com.azimulkabir.actua.model.UndoBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.UUID

/** The History screen's steps, read from and undone through a real budget database. */
class TransactionHistoryDatabaseTest {
    @Test
    fun deletionsMadeBeforeAreListedAndRestoredOnBothClients() = withDatabase { local ->
        withDatabase { peer ->
            val original = local.fetchAllAliveTransactions().associateBy { it.id }
            ActualTransactionWriter(local).deleteTransactions(
                listOf("ordinary", "split-parent", "transfer-out").map { requireNotNull(local.fetchTransaction(it)) },
            )
            assertTrue(local.fetchAllAliveTransactions().isEmpty())

            // A later session: a new writer that never saw the deletion.
            val writer = ActualTransactionWriter(local)
            val deleted = deleted(local)
            assertEquals(setOf("ordinary", "split-parent", "transfer-out"), deleted.map { it.transactionId }.toSet())
            val ordinary = deleted.single { it.transactionId == "ordinary" }
            assertEquals("Store", ordinary.payeeName)
            assertEquals("Checking", ordinary.accountName)
            assertEquals("Groceries", ordinary.categoryName)
            assertEquals(-1000L, ordinary.amountCents)

            deleted.filter { it.transactionId != "split-parent" }.forEach {
                assertEquals(HistoryUndoResult.DONE, writer.undoHistoryStep(it.transactionId, it.id))
            }
            assertEquals(original.getValue("ordinary"), local.fetchTransactionRow("ordinary"))
            assertEquals(original.getValue("transfer-out"), local.fetchTransactionRow("transfer-out"))
            assertEquals(original.getValue("transfer-in"), local.fetchTransactionRow("transfer-in"))

            peer.receiveMessages(messages(local))
            assertEquals(local.fetchAllAliveTransactions(), peer.fetchAllAliveTransactions())
        }
    }

    @Test
    fun restoringASplitWhoseHistoryIsLoggedBringsBackEveryLineAndTransfer() = withDatabase { database ->
        val writer = ActualTransactionWriter(database)
        logEverything(database)
        val original = database.fetchAllAliveTransactions().associateBy { it.id }
        writer.deleteTransaction(requireNotNull(database.fetchTransaction("split-parent")))

        val entry = deleted(database).single()
        assertTrue(entry.isSplit)
        assertEquals(HistoryUndoResult.DONE, writer.undoHistoryStep(entry.transactionId, entry.id))
        assertEquals(original, database.fetchAllAliveTransactions().associateBy { it.id })
        assertTrue(deleted(database).isEmpty())
        assertEquals(HistoryKind.RESTORED, database.transactionHistory(50, false).entries.first().kind)
    }

    @Test
    fun restoringATransferToASplitLineLinksTheLineAgain() = withDatabase { database ->
        val writer = ActualTransactionWriter(database)
        logEverything(database)
        val original = database.fetchAllAliveTransactions().associateBy { it.id }
        writer.deleteTransaction(requireNotNull(database.fetchTransaction("savings-leg")))

        val entry = deleted(database).single()
        assertEquals("savings-leg", entry.transactionId)
        assertEquals(HistoryUndoResult.DONE, writer.undoHistoryStep(entry.transactionId, entry.id))
        assertEquals(original, database.fetchAllAliveTransactions().associateBy { it.id })
    }

    @Test
    fun anEditShowsItsValuesAndCanBeUndoneOnce() = withDatabase { database ->
        var now = 100_000L
        val writer = ActualTransactionWriter(database, nowMillis = { now })
        val before = requireNotNull(database.fetchTransactionRow("ordinary"))
        writer.updateTransaction(before, setOf("amount", "category"))
        now += 60_000
        writer.updateTransaction(before.copy(amountCents = -2500, categoryId = "rent"), setOf("amount", "category"))

        val entry = database.transactionHistory(50, false).entries.first()
        assertEquals(HistoryKind.EDITED, entry.kind)
        assertNull(entry.undoBlock)
        assertEquals(
            listOf(
                HistoryChange(HistoryField.AMOUNT, HistoryValue.Money(-1000), HistoryValue.Money(-2500)),
                HistoryChange(HistoryField.CATEGORY, HistoryValue.Text("Groceries"), HistoryValue.Text("Rent")),
            ),
            entry.changes,
        )
        assertEquals(HistoryUndoResult.DONE, writer.undoHistoryStep(entry.transactionId, entry.id))
        assertEquals(before, database.fetchTransactionRow("ordinary"))
        val log = messages(database)
        assertEquals(HistoryUndoResult.CHANGED, writer.undoHistoryStep(entry.transactionId, entry.id))
        assertEquals(log, messages(database))
    }

    @Test
    fun aChangeThatArrivesAfterTheListWasLoadedRefusesTheUndo() = withDatabase { database ->
        var now = 100_000L
        val writer = ActualTransactionWriter(database, nowMillis = { now })
        val before = requireNotNull(database.fetchTransactionRow("ordinary"))
        writer.updateTransaction(before, setOf("amount"))
        now += 60_000
        writer.updateTransaction(before.copy(amountCents = -2500), setOf("amount"))
        val entry = database.transactionHistory(50, false).entries.first()

        database.receiveMessages(listOf(
            CrdtMessage(HlcTimestamp(now + 60_000, 0, "peer"), "transactions", "ordinary", "notes", "S:edited"),
        ))

        assertEquals(HistoryUndoResult.CHANGED, writer.undoHistoryStep(entry.transactionId, entry.id))
        assertEquals(-2500L, database.fetchTransactionRow("ordinary")?.amountCents)
        assertEquals(UndoBlock.CHANGED_SINCE,
            database.transactionHistory(50, false).entries.single { it.id == entry.id }.undoBlock)
    }

    @Test
    fun aTransactionOfADeletedAccountStaysDeleted() = withDatabase { database ->
        val writer = ActualTransactionWriter(database)
        writer.deleteTransaction(requireNotNull(database.fetchTransaction("transfer-out")))
        database.receiveMessages(listOf(
            CrdtMessage(HlcTimestamp(1_000, 0, "peer"), "accounts", "savings", "tombstone", "N:1"),
        ))
        val entry = deleted(database).single()

        assertEquals(HistoryUndoResult.ACCOUNT_DELETED, writer.undoHistoryStep(entry.transactionId, entry.id))
        assertNull(database.fetchTransaction("transfer-out"))
    }

    @Test
    fun olderChangesLoadOnRequest() = withDatabase { database ->
        var now = 100_000L
        val writer = ActualTransactionWriter(database, nowMillis = { now })
        listOf("ordinary", "transfer-out").forEach { id ->
            writer.deleteTransaction(requireNotNull(database.fetchTransaction(id)))
            now += 60_000
        }

        val first = database.transactionHistory(1, true)
        assertEquals(listOf("transfer-out"), first.entries.map { it.transactionId })
        assertTrue(first.hasMore)
        val all = database.transactionHistory(10, true)
        assertEquals(listOf("transfer-out", "ordinary"), all.entries.map { it.transactionId })
        assertFalse(all.hasMore)
    }

    private fun deleted(database: ActualBudgetDatabase): List<TransactionHistoryEntry> =
        database.transactionHistory(50, deletedOnly = true).entries

    /** Gives the fixture rows, which are inserted without a log, the log a budget that never reset sync has. */
    private fun logEverything(database: ActualBudgetDatabase) {
        var counter = 0
        database.receiveMessages(database.fetchAllAliveTransactions().flatMap { row ->
            listOf(
                "acct" to "S:${row.accountId}", "date" to "N:${row.date}", "amount" to "N:${row.amountCents}",
                "description" to (row.payeeId?.let { "S:$it" } ?: "0:"),
                "transferred_id" to (row.transferId?.let { "S:$it" } ?: "0:"),
            ).map { (column, value) ->
                CrdtMessage(HlcTimestamp(1_000, counter++, "peer"), "transactions", row.id, column, value)
            }
        })
    }

    private fun messages(database: ActualBudgetDatabase): List<CrdtMessage> =
        database.getMessagesSince(HlcTimestamp.ZERO.toString()).filter { it.dataset == "transactions" }

    private fun withDatabase(block: (ActualBudgetDatabase) -> Unit) {
        val file = createDatabaseFile()
        try {
            ActualBudgetDatabase.open(file).use(block)
        } finally {
            file.delete()
        }
    }

    private fun createDatabaseFile(): File {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "transaction-history-${UUID.randomUUID()}.sqlite")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE accounts (id TEXT PRIMARY KEY, name TEXT, type TEXT, offbudget INTEGER, closed INTEGER, tombstone INTEGER, sort_order REAL)")
            db.execSQL("CREATE TABLE category_groups (id TEXT PRIMARY KEY, name TEXT, is_income INTEGER, hidden INTEGER, tombstone INTEGER, sort_order REAL)")
            db.execSQL("CREATE TABLE categories (id TEXT PRIMARY KEY, name TEXT, cat_group TEXT, is_income INTEGER, hidden INTEGER, tombstone INTEGER, sort_order REAL)")
            db.execSQL("CREATE TABLE category_mapping (id TEXT PRIMARY KEY, transferId TEXT)")
            db.execSQL("CREATE TABLE payees (id TEXT PRIMARY KEY, name TEXT, transfer_acct TEXT, tombstone INTEGER)")
            db.execSQL("CREATE TABLE payee_mapping (id TEXT PRIMARY KEY, targetId TEXT)")
            db.execSQL("CREATE TABLE transactions (id TEXT PRIMARY KEY, isParent INTEGER, isChild INTEGER, acct TEXT, category TEXT, amount INTEGER, description TEXT, notes TEXT, date INTEGER, imported_description TEXT, transferred_id TEXT, cleared INTEGER, reconciled INTEGER, sort_order REAL, tombstone INTEGER, parent_id TEXT, financial_id TEXT, pending INTEGER DEFAULT 0, raw_synced_data TEXT)")
            db.execSQL("CREATE TABLE zero_budgets (id TEXT PRIMARY KEY, month INTEGER, category TEXT, amount INTEGER, carryover INTEGER)")
            db.execSQL("CREATE TABLE messages_clock (id INTEGER PRIMARY KEY, clock TEXT)")
            db.execSQL("CREATE TABLE messages_crdt (id INTEGER PRIMARY KEY, timestamp TEXT NOT NULL UNIQUE, dataset TEXT NOT NULL, row TEXT NOT NULL, `column` TEXT NOT NULL, value BLOB NOT NULL)")
            db.execSQL("CREATE TABLE preferences (id TEXT PRIMARY KEY, value TEXT)")
            db.execSQL("CREATE TABLE rules (id TEXT PRIMARY KEY, stage TEXT, conditions_op TEXT, conditions TEXT, actions TEXT, tombstone INTEGER)")
            db.execSQL("CREATE TABLE schedules (id TEXT PRIMARY KEY, rule TEXT, name TEXT, posts_transaction INTEGER, completed INTEGER, custom_upcoming_length TEXT, tombstone INTEGER)")
            db.execSQL("CREATE TABLE schedules_next_date (id TEXT PRIMARY KEY, schedule_id TEXT, local_next_date INTEGER, local_next_date_ts INTEGER, base_next_date INTEGER, base_next_date_ts INTEGER)")

            db.execSQL("INSERT INTO accounts VALUES ('checking','Checking','checking',0,0,0,1), ('savings','Savings','savings',0,0,0,2)")
            db.execSQL("INSERT INTO category_groups VALUES ('essential','Essentials',0,0,0,1)")
            db.execSQL("INSERT INTO categories VALUES ('grocery','Groceries','essential',0,0,0,1), ('rent','Rent','essential',0,0,0,2)")
            db.execSQL("INSERT INTO category_mapping VALUES ('grocery','grocery'), ('rent','rent')")
            db.execSQL("INSERT INTO payees VALUES ('store','Store',NULL,0), ('transfer-savings','','savings',0), ('transfer-checking','','checking',0)")
            db.execSQL("INSERT INTO payee_mapping VALUES ('store','store'), ('transfer-savings','transfer-savings'), ('transfer-checking','transfer-checking')")

            insert(db, "ordinary", 0, 0, "checking", "grocery", -1000, "store", 20260901, 1.0)
            insert(db, "transfer-out", 0, 0, "checking", null, -1000, "transfer-savings", 20260902, 2.0, transfer = "transfer-in")
            insert(db, "transfer-in", 0, 0, "savings", null, 1000, "transfer-checking", 20260902, 2.0, transfer = "transfer-out")
            // A split whose second child is a transfer to savings (Actual keeps the parent out of the pair).
            insert(db, "split-parent", 1, 0, "checking", null, -1000, "store", 20260903, 3.0)
            insert(db, "split-plain", 0, 1, "checking", "grocery", -600, "store", 20260903, 2.0, parent = "split-parent")
            insert(db, "split-transfer", 0, 1, "checking", null, -400, "transfer-savings", 20260903, 1.0,
                transfer = "savings-leg", parent = "split-parent")
            insert(db, "savings-leg", 0, 0, "savings", null, 400, "transfer-checking", 20260903, 3.0, transfer = "split-transfer")
        }
        return file
    }

    private fun insert(
        db: SQLiteDatabase, id: String, parentFlag: Int, childFlag: Int, account: String, category: String?,
        amount: Int, payee: String?, date: Int, sort: Double, transfer: String? = null, parent: String? = null,
    ) {
        db.execSQL(
            "INSERT INTO transactions VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
            arrayOf<Any?>(id, parentFlag, childFlag, account, category, amount, payee, null, date, null, transfer, 0, 0, sort, 0, parent, null, 0, null),
        )
    }
}
