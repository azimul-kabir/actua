package com.azimulkabir.actua.data.budget

import com.azimulkabir.actua.data.budget.TransactionHistory.Block
import com.azimulkabir.actua.data.budget.TransactionHistory.Cell
import com.azimulkabir.actua.data.budget.TransactionHistory.Kind
import com.azimulkabir.actua.data.sync.CrdtMessage
import com.azimulkabir.actua.data.sync.HlcTimestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionHistoryTest {
    private var counter = 0

    private fun message(millis: Long, row: String, column: String, value: String, node: String = "phone") =
        CrdtMessage(HlcTimestamp(millis, counter++, node), "transactions", row, column, value)

    private fun added(millis: Long, row: String, amount: Long = -1000, vararg extra: Pair<String, String>) =
        listOf("acct" to "S:checking", "date" to "N:20260901", "amount" to "N:$amount", "tombstone" to "N:0", *extra)
            .map { (column, value) -> message(millis, row, column, value) }

    private fun row(vararg cells: Pair<String, String>) = mapOf("acct" to "S:checking", "tombstone" to "N:0") + cells

    @Test
    fun addingEditingAndDeletingAreSeparateSteps() {
        val log = added(1_000, "a") + message(10_000, "a", "amount", "N:-1500") + message(20_000, "a", "tombstone", "N:1")

        val steps = TransactionHistory.steps(log, mapOf("a" to row("tombstone" to "N:1")))

        assertEquals(listOf(Kind.ADDED, Kind.EDITED, Kind.DELETED), steps.map { it.kind })
        assertEquals("N:-1000", steps[1].before[Cell("a", "amount")])
        assertEquals("N:-1500", steps[2].snapshot["amount"])
        assertEquals(listOf(Block.NOT_UNDOABLE, Block.CHANGED_SINCE, null), steps.map { it.block })
        assertEquals(listOf(Cell("a", "tombstone") to "N:0"), steps[2].inverse)
    }

    @Test
    fun stepsStaySeparateWhenTheClockStandsStill() {
        val log = added(1_000, "a") + message(1_000, "a", "notes", "S:one") + message(1_000, "a", "notes", "S:two") +
            message(1_000, "a", "tombstone", "N:1") + message(1_000, "a", "tombstone", "N:0")

        val steps = TransactionHistory.steps(log, mapOf("a" to row()))

        assertEquals(Kind.DELETED, steps[steps.lastIndex - 1].kind)
        assertEquals(Kind.RESTORED, steps.last().kind)
        assertEquals("S:two", steps.last().snapshot["notes"])
    }

    @Test
    fun aBulkDeletionGivesOneStepPerTransaction() {
        val log = added(1_000, "a") + added(1_000, "b") +
            message(9_000, "a", "tombstone", "N:1") + message(9_000, "b", "tombstone", "N:1")

        val deleted = TransactionHistory.steps(log, mapOf("a" to row(), "b" to row())).filter { it.kind == Kind.DELETED }

        assertEquals(listOf("a", "b"), deleted.map { it.rootId })
    }

    @Test
    fun deletingATransferIsOneStepThatRestoresBothSidesAndTheLink() {
        val log = added(1_000, "out", extra = arrayOf("transferred_id" to "S:in")) +
            added(1_000, "in", 1000, "transferred_id" to "S:out") +
            message(9_000, "out", "transferred_id", "0:") + message(9_000, "out", "tombstone", "N:1") +
            message(9_000, "in", "tombstone", "N:1")
        val rows = mapOf(
            "out" to row("transferred_id" to "0:", "tombstone" to "N:1"),
            "in" to row("transferred_id" to "S:out", "tombstone" to "N:1"),
        )

        val steps = TransactionHistory.steps(log, rows)

        assertEquals(listOf(Kind.ADDED, Kind.DELETED), steps.map { it.kind })
        val deletion = steps.last()
        assertEquals("out", deletion.rootId)
        assertEquals(
            mapOf(
                Cell("out", "tombstone") to "N:0", Cell("in", "tombstone") to "N:0",
                Cell("out", "transferred_id") to "S:in",
            ),
            deletion.inverse.toMap(),
        )
    }

    @Test
    fun aTransferDeletedAfterASyncResetFindsItsLinkFromTheOtherSide() {
        val log = listOf(
            message(9_000, "out", "transferred_id", "0:"), message(9_000, "out", "tombstone", "N:1"),
            message(9_000, "in", "tombstone", "N:1"),
        )
        val rows = mapOf(
            "out" to row("transferred_id" to "0:", "tombstone" to "N:1"),
            "in" to row("transferred_id" to "S:out", "tombstone" to "N:1"),
        )

        val deletion = TransactionHistory.steps(log, rows).single()

        assertNull(deletion.block)
        assertEquals("S:in", deletion.inverse.toMap()[Cell("out", "transferred_id")])
    }

    @Test
    fun splitLinesBelongToTheirParentsStep() {
        val log = added(1_000, "p", extra = arrayOf("isParent" to "N:1")) +
            added(1_000, "p/1", -600, "parent_id" to "S:p") + added(1_000, "p/2", -400, "parent_id" to "S:p") +
            listOf("p", "p/1", "p/2").map { message(9_000, it, "tombstone", "N:1") }
        val rows = mapOf("p" to row(), "p/1" to row("parent_id" to "S:p"), "p/2" to row("parent_id" to "S:p"))

        val steps = TransactionHistory.steps(log, rows)

        assertEquals(listOf("p", "p"), steps.map { it.rootId })
        assertEquals(setOf("p", "p/1", "p/2"), steps.last().inverse.map { it.first.row }.toSet())
    }

    @Test
    fun undoingAnEditRemovesTheRowsItAdded() {
        val log = added(1_000, "p") + message(9_000, "p", "isParent", "N:1") +
            added(9_000, "p/1", -600, "parent_id" to "S:p") + message(20_000, "x", "amount", "N:1")
        val withParentFlag = listOf(message(1_000, "p", "isParent", "N:0")) + log

        val edit = TransactionHistory.steps(withParentFlag, mapOf("p" to row(), "p/1" to row("parent_id" to "S:p")))
            .single { it.rootId == "p" && it.kind == Kind.EDITED }

        assertEquals(mapOf(Cell("p/1", "tombstone") to "N:1", Cell("p", "isParent") to "N:0"), edit.inverse.toMap())
    }

    @Test
    fun anEditWithoutItsOldValueOrOnAReconciledRowIsNotUndoable() {
        val edit = listOf(message(9_000, "a", "amount", "N:-5"))
        assertEquals(Block.UNKNOWN_VALUES, TransactionHistory.steps(edit, mapOf("a" to row())).single().block)

        val known = added(1_000, "a") + message(9_000, "a", "amount", "N:-5")
        assertEquals(Block.RECONCILED, TransactionHistory.steps(known, mapOf("a" to row("reconciled" to "N:1"))).last().block)
    }

    @Test
    fun reorderingLaterDoesNotBlockUndoButAnotherDevicesEditDoes() {
        val edited = added(1_000, "a") + message(9_000, "a", "amount", "N:-5")
        val reordered = edited + message(20_000, "a", "sort_order", "N:7")
        assertNull(TransactionHistory.steps(reordered, mapOf("a" to row()))[1].block)

        val changed = edited + message(20_000, "a", "notes", "S:laptop", node = "laptop")
        assertEquals(Block.CHANGED_SINCE, TransactionHistory.steps(changed, mapOf("a" to row()))[1].block)
    }

    @Test
    fun aDeletedTransactionCanComeBackAfterALaterEditElsewhere() {
        val log = added(1_000, "a") + message(9_000, "a", "tombstone", "N:1") +
            message(20_000, "a", "notes", "S:laptop", node = "laptop")

        val deletion = TransactionHistory.steps(log, mapOf("a" to row("tombstone" to "N:1"))).single { it.kind == Kind.DELETED }

        assertEquals(listOf(Cell("a", "tombstone") to "N:0"), deletion.inverse)
    }
}
