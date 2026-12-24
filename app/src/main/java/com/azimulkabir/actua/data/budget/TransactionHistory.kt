package com.azimulkabir.actua.data.budget

import com.azimulkabir.actua.data.sync.CrdtMessage
import kotlin.math.abs

/**
 * Turns the transaction cells of the message log back into the steps a person took: added, edited,
 * deleted or restored one transaction. A step covers a whole split and, for a transfer, both sides.
 * Pure logic; [TransactionHistoryReader] supplies the log and the current rows.
 */
internal object TransactionHistory {
    enum class Kind { ADDED, EDITED, DELETED, RESTORED }

    /** Why a step can't be undone. */
    enum class Block { NOT_UNDOABLE, CHANGED_SINCE, UNKNOWN_VALUES, RECONCILED }

    data class Cell(val row: String, val column: String)

    data class Step(
        /** Timestamp of the step's first message on [rootId]; unique in the log. */
        val id: String,
        val kind: Kind,
        val rootId: String,
        val atMillis: Long,
        val endMillis: Long,
        val messages: List<CrdtMessage>,
        /** Value of each written cell before the step; a cell missing here is not in the log. */
        val before: Map<Cell, String>,
        /** What the log says about the root row right after the step, by column. */
        val snapshot: Map<String, String>,
        /** Cells that put everything back, deleted rows first. Empty when [block] is set. */
        val inverse: List<Pair<Cell, String>>,
        val block: Block?,
        /** Split lines of [rootId] the step wrote to. */
        val lineIds: Set<String>,
    )

    private class Group(val root: String, val firstIndex: Int) {
        val messages = mutableListOf<CrdtMessage>()
        val cells = mutableSetOf<Cell>()
        val before = mutableMapOf<Cell, String>()
        val newRows = mutableSetOf<String>()
        var snapshot = emptyMap<String, String>()
        /** Cells of this transaction written after this group, bookkeeping aside. */
        var laterCells = emptySet<Cell>()
        val start get() = messages.first().timestamp
        val end get() = messages.last().timestamp
        fun writes(column: String, value: String) =
            messages.any { it.row == root && it.column == column && it.value == value }
        val deletesRoot get() = writes("tombstone", TRUE)
    }

    /** Messages one action writes are milliseconds apart; a pause longer than this starts a new step. */
    private const val STEP_GAP_MILLIS = 1_000L
    private const val TRUE = "N:1"
    private const val FALSE = "N:0"
    private const val NULL = "0:"
    private val creationColumns = setOf("acct", "date", "amount")

    /** Bookkeeping cells: writing one doesn't stop an earlier step from being undone. */
    private val quietColumns = setOf("sort_order", "imported_description", "financial_id", "raw_synced_data", "pending")

    /** The row id in a text cell, or null. */
    fun idIn(value: String?): String? = value?.takeIf { it.startsWith("S:") }?.drop(2)?.takeIf(String::isNotEmpty)

    /**
     * Steps in [messages] (every log entry of the given transaction rows), oldest first. [rows] holds
     * the current cells of those rows, serialized as in the log.
     */
    fun steps(messages: List<CrdtMessage>, rows: Map<String, Map<String, String>>): List<Step> {
        val sorted = messages.sortedWith(
            compareBy<CrdtMessage>({ it.timestamp.millis }, { it.timestamp.counter }, { it.timestamp.node }),
        )
        val parents = mutableMapOf<String, String>()
        sorted.forEach { message ->
            if (message.column == "parent_id") idIn(message.value)?.let { parents[message.row] = it }
        }
        rows.forEach { (id, cells) -> idIn(cells["parent_id"])?.let { parents[id] = it } }
        fun rootOf(row: String) = parents[row] ?: row

        val groups = group(sorted, ::rootOf)
        val byRoot = groups.groupBy(Group::root)
        byRoot.values.forEach { ofRoot ->
            var later = emptySet<Cell>()
            ofRoot.asReversed().forEach { group ->
                group.laterCells = later
                later = later + group.cells.filter { it.column !in quietColumns }
            }
        }
        return pairTransfers(groups, byRoot, linkedRoots(sorted, rows, ::rootOf))
            .map { step(it, rows) }
            .sortedBy(Step::endMillis)
    }

    private fun group(sorted: List<CrdtMessage>, rootOf: (String) -> String): List<Group> {
        val values = mutableMapOf<Cell, String>()
        val knownRows = mutableSetOf<String>()
        val open = mutableMapOf<String, Group>()
        val groups = mutableListOf<Group>()

        fun close(group: Group) {
            group.messages.forEach { message ->
                val cell = Cell(message.row, message.column)
                values[cell]?.let { group.before[cell] = it }
            }
            group.messages.groupBy(CrdtMessage::row).forEach { (row, written) ->
                if (row !in knownRows && written.mapTo(mutableSetOf(), CrdtMessage::column).containsAll(creationColumns)) {
                    group.newRows += row
                }
            }
            group.messages.forEach {
                values[Cell(it.row, it.column)] = it.value
                knownRows += it.row
            }
            group.snapshot = snapshotColumns.mapNotNull { column ->
                values[Cell(group.root, column)]?.let { column to it }
            }.toMap()
        }

        sorted.forEachIndexed { index, message ->
            val root = rootOf(message.row)
            val cell = Cell(message.row, message.column)
            val current = open[root]
            // Deleting writes the tombstone and unlinks a transfer, so a tombstone after any other
            // cell of the same row is a new action even when the clock didn't advance.
            val deletesAfterEdit = current != null && message.row == root && message.column == "tombstone" &&
                message.value == TRUE && current.messages.any { it.row == root && it.column != "transferred_id" }
            val group = if (current == null || current.end.node != message.timestamp.node ||
                message.timestamp.millis - current.end.millis > STEP_GAP_MILLIS ||
                cell in current.cells || deletesAfterEdit
            ) {
                current?.let(::close)
                Group(root, index).also { open[root] = it; groups += it }
            } else current
            group.messages += message
            group.cells += cell
        }
        open.values.forEach(::close)
        return groups
    }

    /** Roots joined by a transfer now or at any time in the log. */
    private fun linkedRoots(
        messages: List<CrdtMessage>,
        rows: Map<String, Map<String, String>>,
        rootOf: (String) -> String,
    ): Map<String, Set<String>> {
        val linked = mutableMapOf<String, MutableSet<String>>()
        fun link(row: String, other: String) {
            val first = rootOf(row)
            val second = rootOf(other)
            if (first == second) return
            linked.getOrPut(first) { mutableSetOf() } += second
            linked.getOrPut(second) { mutableSetOf() } += first
        }
        messages.forEach { if (it.column == "transferred_id") idIn(it.value)?.let { other -> link(it.row, other) } }
        rows.forEach { (id, cells) -> idIn(cells["transferred_id"])?.let { link(id, it) } }
        return linked
    }

    /** Joins the groups one action wrote on both sides of a transfer. */
    private fun pairTransfers(
        groups: List<Group>,
        byRoot: Map<String, List<Group>>,
        linked: Map<String, Set<String>>,
    ): List<List<Group>> {
        val sets = groups.associateWithTo(mutableMapOf<Group, MutableList<Group>>()) { mutableListOf(it) }
        groups.forEach { group ->
            linked[group.root].orEmpty().forEach { otherRoot ->
                val partner = byRoot[otherRoot].orEmpty()
                    .filter { it.start.node == group.start.node && near(it, group) }
                    .minByOrNull { abs(it.firstIndex - group.firstIndex) } ?: return@forEach
                val set = sets.getValue(group)
                val other = sets.getValue(partner)
                if (set !== other && set.none { mine -> other.any { it.root == mine.root } }) {
                    set += other
                    other.forEach { sets[it] = set }
                }
            }
        }
        val seen = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<List<Group>, Boolean>())
        return groups.map(sets::getValue).filter(seen::add)
    }

    private fun near(first: Group, second: Group): Boolean =
        first.start.millis <= second.end.millis + STEP_GAP_MILLIS &&
            second.start.millis <= first.end.millis + STEP_GAP_MILLIS

    private fun step(groups: List<Group>, rows: Map<String, Map<String, String>>): Step {
        // Deleting one side of a transfer unlinks that side and only tombstones the other, while
        // turning a transfer into an expense edits the kept side. The step belongs to the side acted on.
        val ordered = groups.sortedBy(Group::firstIndex)
        val main = ordered.firstOrNull { it.deletesRoot && it.writes("transferred_id", NULL) }
            ?: ordered.firstOrNull { !it.deletesRoot }
            ?: ordered.first()
        val kind = when {
            main.deletesRoot -> Kind.DELETED
            main.root in main.newRows -> Kind.ADDED
            main.writes("tombstone", FALSE) -> Kind.RESTORED
            else -> Kind.EDITED
        }
        val messages = ordered.flatMap(Group::messages)
        val before = buildMap<Cell, String> { ordered.forEach { putAll(it.before) } }
        val newRows = ordered.flatMapTo(mutableSetOf(), Group::newRows)
        val inverse = inverse(kind, messages, before, newRows, rows)
        val block = when {
            kind == Kind.ADDED || kind == Kind.RESTORED -> Block.NOT_UNDOABLE
            // A transaction that is still deleted can come back even if another device edited it meanwhile.
            kind == Kind.DELETED && ordered.any { group -> group.cells.any { it in group.laterCells } } -> Block.CHANGED_SINCE
            kind == Kind.EDITED && ordered.any { it.laterCells.isNotEmpty() } -> Block.CHANGED_SINCE
            kind == Kind.EDITED && rows[main.root]?.get("reconciled") == TRUE -> Block.RECONCILED
            inverse == null -> Block.UNKNOWN_VALUES
            else -> null
        }
        return Step(
            id = main.start.toString(),
            kind = kind,
            rootId = main.root,
            atMillis = main.start.millis,
            endMillis = ordered.maxOf { it.end.millis },
            messages = messages,
            before = before,
            snapshot = main.snapshot,
            inverse = if (block == null) inverse.orEmpty() else emptyList(),
            block = block,
            lineIds = main.messages.mapTo(mutableSetOf(), CrdtMessage::row) - main.root,
        )
    }

    /** Null when a value to put back isn't known. */
    private fun inverse(
        kind: Kind,
        messages: List<CrdtMessage>,
        before: Map<Cell, String>,
        newRows: Set<String>,
        rows: Map<String, Map<String, String>>,
    ): List<Pair<Cell, String>>? {
        val stepRows = messages.mapTo(linkedSetOf(), CrdtMessage::row)
        val cells = newRows.map { Cell(it, "tombstone") to TRUE } +
            messages.filter { it.row !in newRows }.map { message ->
                val cell = Cell(message.row, message.column)
                val value = before[cell] ?: when {
                    message.column in quietColumns -> return@map null
                    // Rows from before a sync reset have no log, but only a live row can be deleted.
                    message.column == "tombstone" && message.value == TRUE -> FALSE
                    message.column == "transferred_id" && kind == Kind.DELETED -> stepRows.firstOrNull { other ->
                        val link = before[Cell(other, "transferred_id")] ?: rows[other]?.get("transferred_id")
                        other != message.row && idIn(link) == message.row
                    }?.let { "S:$it" } ?: return null
                    else -> return null
                }
                cell to value
            }.filterNotNull()
        return cells.sortedBy { (cell, _) -> cell.column != "tombstone" }
    }

    private val snapshotColumns =
        listOf("acct", "date", "description", "category", "amount", "notes", "isParent")
}
