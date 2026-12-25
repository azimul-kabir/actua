package com.azimulkabir.actua.data.budget

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.azimulkabir.actua.data.budget.TransactionHistory.Cell
import com.azimulkabir.actua.data.sync.CrdtMessage
import com.azimulkabir.actua.data.sync.CrdtValue
import com.azimulkabir.actua.data.sync.HlcTimestamp
import com.azimulkabir.actua.model.HistoryChange
import com.azimulkabir.actua.model.HistoryField
import com.azimulkabir.actua.model.HistoryKind
import com.azimulkabir.actua.model.HistoryValue
import com.azimulkabir.actua.model.TransactionHistoryEntry
import com.azimulkabir.actua.model.TransactionHistoryPage
import com.azimulkabir.actua.model.UndoBlock

/** Reads [TransactionHistory] steps from a budget's own message log. Never writes. */
internal class TransactionHistoryReader(private val database: SQLiteDatabase) {
    private class Loaded(val messages: List<CrdtMessage>, val rows: Map<String, Map<String, String>>) {
        val steps by lazy { TransactionHistory.steps(messages, rows) }
    }

    /**
     * The steps of the [limit] most recently changed transactions, newest first. With [deletedOnly],
     * only the deletions of transactions that are still deleted.
     */
    fun page(limit: Int, deletedOnly: Boolean): TransactionHistoryPage {
        val seeds = recentRows(limit + 1, deletedOnly)
        val hasMore = seeds.size > limit
        val shown = seeds.take(limit)
        if (shown.isEmpty()) return TransactionHistoryPage(emptyList(), false)
        val loaded = load(shown.map { it.first })
        // Older steps of a listed transaction may have neighbours that aren't loaded yet.
        val oldest = if (hasMore) shown.last().second else Long.MIN_VALUE
        val names = Names()
        val entries = loaded.steps.asReversed().filter { step ->
            step.endMillis >= oldest && (!deletedOnly || step.kind == TransactionHistory.Kind.DELETED &&
                step.block != TransactionHistory.Block.CHANGED_SINCE && loaded.rows[step.rootId]?.get("tombstone") == "N:1")
        }.mapNotNull { entry(it, loaded.rows, names) }
        return TransactionHistoryPage(entries, hasMore)
    }

    fun step(rootId: String, stepId: String): TransactionHistory.Step? =
        load(listOf(rootId)).steps.firstOrNull { it.rootId == rootId && it.id == stepId }

    /** Whether every row [step] would leave in the budget belongs to an account that still exists. */
    fun accountsExist(step: TransactionHistory.Step): Boolean {
        val removed = step.inverse.filter { (cell, value) -> cell.column == "tombstone" && value == "N:1" }
            .mapTo(mutableSetOf()) { it.first.row }
        val touched = step.inverse.map { it.first.row }.distinct() - removed
        val rows = rowCells(touched)
        val accounts = touched.map { row ->
            TransactionHistory.idIn(step.inverse.firstOrNull { it.first == Cell(row, "acct") }?.second ?: rows[row]?.get("acct"))
        }.toSet()
        val live = ids("SELECT id FROM accounts WHERE tombstone = 0 OR tombstone IS NULL")
        return accounts.all { it in live }
    }

    private fun recentRows(limit: Int, deletedOnly: Boolean): List<Pair<String, Long>> = database.rawQuery(
        if (deletedOnly) {
            """
                SELECT m.row, MAX(m.timestamp) AS newest FROM messages_crdt m
                JOIN transactions t ON t.id = m.row
                WHERE m.dataset = 'transactions' AND m.column = 'tombstone'
                  AND t.tombstone = 1 AND (t.isChild = 0 OR t.isChild IS NULL)
                GROUP BY m.row ORDER BY newest DESC LIMIT $limit
            """
        } else {
            """
                SELECT row, MAX(timestamp) AS newest FROM messages_crdt
                WHERE dataset = 'transactions'
                GROUP BY row ORDER BY newest DESC LIMIT $limit
            """
        }.trimIndent(),
        null,
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(cursor.getString(0) to (HlcTimestamp.parse(cursor.getString(1))?.millis ?: continue))
            }
        }
    }

    /** The log and current cells of [seeds], their split families and their transfer counterparts. */
    private fun load(seeds: List<String>): Loaded {
        val messages = mutableListOf<CrdtMessage>()
        val rows = mutableMapOf<String, Map<String, String>>()
        val seen = mutableSetOf<String>()
        var frontier = seeds.toSet()
        // Deep enough for split child -> parent -> siblings -> transfer counterparts -> their splits.
        repeat(MAX_ROUNDS) {
            if (frontier.isEmpty()) return@repeat
            seen += frontier
            val found = rowCells(frontier)
            val log = log(frontier)
            rows += found
            messages += log
            val next = mutableSetOf<String>()
            found.values.forEach { cells ->
                TransactionHistory.idIn(cells["parent_id"])?.let(next::add)
                TransactionHistory.idIn(cells["transferred_id"])?.let(next::add)
            }
            log.forEach {
                if (it.column == "transferred_id" || it.column == "parent_id") TransactionHistory.idIn(it.value)?.let(next::add)
            }
            frontier.chunked(CHUNK).forEach { chunk ->
                next += ids("SELECT id FROM transactions WHERE parent_id IN (${marks(chunk)})", chunk)
                next += ids("SELECT id FROM transactions WHERE transferred_id IN (${marks(chunk)})", chunk)
            }
            frontier = next - seen
        }
        return Loaded(messages, rows)
    }

    private fun log(rows: Collection<String>): List<CrdtMessage> = rows.chunked(CHUNK).flatMap { chunk ->
        database.rawQuery(
            "SELECT timestamp, row, column, value FROM messages_crdt WHERE dataset = 'transactions' AND row IN (${marks(chunk)})",
            chunk.toTypedArray(),
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val timestamp = HlcTimestamp.parse(cursor.getString(0)) ?: continue
                    add(CrdtMessage(timestamp, "transactions", cursor.getString(1), cursor.getString(2), cursor.getString(3)))
                }
            }
        }
    }

    private fun rowCells(ids: Collection<String>): Map<String, Map<String, String>> = buildMap {
        ids.chunked(CHUNK).forEach { chunk ->
            database.rawQuery(
                "SELECT id, ${ROW_COLUMNS.joinToString()} FROM transactions WHERE id IN (${marks(chunk)})",
                chunk.toTypedArray(),
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    put(cursor.getString(0), ROW_COLUMNS.withIndex().associate { (index, column) -> column to cursor.cell(index + 1) })
                }
            }
        }
    }

    private fun Cursor.cell(index: Int): String = CrdtValue.serialize(
        when (getType(index)) {
            Cursor.FIELD_TYPE_INTEGER -> getLong(index)
            Cursor.FIELD_TYPE_FLOAT -> getDouble(index)
            Cursor.FIELD_TYPE_STRING -> getString(index)
            else -> null
        },
    )

    private fun ids(sql: String, args: List<String> = emptyList()): Set<String> =
        database.rawQuery(sql, args.toTypedArray()).use { cursor ->
            buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }

    private fun marks(values: List<String>) = values.joinToString { "?" }

    /** Display names, deleted entities included, so an old step still says what it was about. */
    private inner class Names {
        private val accounts = pairs("SELECT id, name FROM accounts")
        private val payees = pairs(
            """
                SELECT ids.id, COALESCE(a.name, p.name) FROM (
                    SELECT id, id AS target FROM payees WHERE id NOT IN (SELECT id FROM payee_mapping)
                    UNION ALL SELECT id, COALESCE(targetId, id) FROM payee_mapping
                ) ids
                JOIN payees p ON p.id = ids.target
                LEFT JOIN accounts a ON a.id = p.transfer_acct
            """.trimIndent(),
        )
        private val categories = pairs(
            """
                SELECT ids.id, c.name FROM (
                    SELECT id, id AS target FROM categories WHERE id NOT IN (SELECT id FROM category_mapping)
                    UNION ALL SELECT id, COALESCE(transferId, id) FROM category_mapping
                ) ids
                JOIN categories c ON c.id = ids.target
            """.trimIndent(),
        )

        fun account(value: String?) = TransactionHistory.idIn(value)?.let(accounts::get)
        fun payee(value: String?) = TransactionHistory.idIn(value)?.let(payees::get)
        fun category(value: String?) = TransactionHistory.idIn(value)?.let(categories::get)

        private fun pairs(sql: String): Map<String, String> = database.rawQuery(sql, null).use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    if (!cursor.isNull(0) && !cursor.isNull(1)) put(cursor.getString(0), cursor.getString(1))
                }
            }
        }
    }

    private fun entry(
        step: TransactionHistory.Step,
        rows: Map<String, Map<String, String>>,
        names: Names,
    ): TransactionHistoryEntry? {
        val row = rows[step.rootId] ?: return null
        fun cell(column: String) = step.snapshot[column] ?: row[column]
        val date = number(cell("date"))?.toInt()?.takeIf { it > 0 } ?: return null
        val changes = if (step.kind == TransactionHistory.Kind.EDITED) changes(step, names) else emptyList()
        // Reordering or bank details only: nothing a person would recognise as a change.
        if (step.kind == TransactionHistory.Kind.EDITED && changes.isEmpty()) return null
        val isSplit = cell("isParent") == "N:1"
        val payee = names.payee(cell("description")) ?: if (isSplit) {
            rows.values.filter { TransactionHistory.idIn(it["parent_id"]) == step.rootId }
                .mapNotNull { names.payee(it["description"]) }.distinct().singleOrNull()
        } else null
        return TransactionHistoryEntry(
            id = step.id,
            transactionId = step.rootId,
            kind = when (step.kind) {
                TransactionHistory.Kind.ADDED -> HistoryKind.ADDED
                TransactionHistory.Kind.EDITED -> HistoryKind.EDITED
                TransactionHistory.Kind.DELETED -> HistoryKind.DELETED
                TransactionHistory.Kind.RESTORED -> HistoryKind.RESTORED
            },
            atMillis = step.atMillis,
            payeeName = payee?.takeIf(String::isNotBlank),
            accountName = names.account(cell("acct")).orEmpty(),
            categoryName = names.category(cell("category")),
            amountCents = number(cell("amount")) ?: 0,
            date = date,
            notes = text(cell("notes")).orEmpty(),
            isSplit = isSplit,
            changes = changes,
            undoBlock = when (step.block) {
                null -> null
                TransactionHistory.Block.NOT_UNDOABLE -> UndoBlock.NOT_UNDOABLE
                TransactionHistory.Block.CHANGED_SINCE -> UndoBlock.CHANGED_SINCE
                TransactionHistory.Block.UNKNOWN_VALUES -> UndoBlock.UNKNOWN_VALUES
                TransactionHistory.Block.RECONCILED -> UndoBlock.RECONCILED
            },
        )
    }

    private fun changes(step: TransactionHistory.Step, names: Names): List<HistoryChange> {
        val written = step.messages.filter { it.row == step.rootId }.associate { it.column to it.value }
        val fields = FIELDS.mapNotNull { (column, field) ->
            val after = written[column] ?: return@mapNotNull null
            val before = step.before[Cell(step.rootId, column)]
            fun value(raw: String): HistoryValue = when (field) {
                HistoryField.AMOUNT -> number(raw)?.let(HistoryValue::Money)
                HistoryField.DATE -> number(raw)?.let { HistoryValue.Day(it.toInt()) }
                HistoryField.CLEARED, HistoryField.RECONCILED -> HistoryValue.Flag(number(raw) == 1L)
                HistoryField.ACCOUNT -> names.account(raw)?.let(HistoryValue::Text)
                HistoryField.PAYEE -> names.payee(raw)?.let(HistoryValue::Text)
                HistoryField.CATEGORY -> names.category(raw)?.let(HistoryValue::Text)
                HistoryField.NOTES -> text(raw)?.takeIf(String::isNotBlank)?.let(HistoryValue::Text)
                HistoryField.SPLIT_LINES -> null
            } ?: HistoryValue.Empty
            val change = HistoryChange(field, before?.let(::value), value(after))
            change.takeIf { it.before != it.after }
        }
        val splitChanged = "isParent" in written && step.before[Cell(step.rootId, "isParent")] != written["isParent"] ||
            step.messages.any { it.row in step.lineIds && it.column !in setOf("sort_order", "cleared", "reconciled") }
        return fields + if (splitChanged) listOf(HistoryChange(HistoryField.SPLIT_LINES, null, null)) else emptyList()
    }

    private fun number(value: String?): Long? = when (val parsed = value?.let(CrdtValue::deserialize)) {
        is CrdtValue.Integer -> parsed.value
        is CrdtValue.Decimal -> parsed.value.toLong()
        else -> null
    }

    private fun text(value: String?): String? = (value?.let(CrdtValue::deserialize) as? CrdtValue.Text)?.value

    private companion object {
        const val CHUNK = 300
        const val MAX_ROUNDS = 6
        val ROW_COLUMNS = listOf(
            "acct", "date", "description", "category", "amount", "notes", "reconciled",
            "transferred_id", "isParent", "parent_id", "tombstone",
        )
        val FIELDS = listOf(
            "amount" to HistoryField.AMOUNT, "date" to HistoryField.DATE, "description" to HistoryField.PAYEE,
            "category" to HistoryField.CATEGORY, "acct" to HistoryField.ACCOUNT, "notes" to HistoryField.NOTES,
            "cleared" to HistoryField.CLEARED, "reconciled" to HistoryField.RECONCILED,
        )
    }
}
