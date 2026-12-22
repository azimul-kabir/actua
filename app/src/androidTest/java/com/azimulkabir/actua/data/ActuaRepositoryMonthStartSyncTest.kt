package com.azimulkabir.actua.data

import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.data.budget.ActiveBudgetStore
import com.azimulkabir.actua.data.budget.BudgetFileManager
import com.azimulkabir.actua.data.budget.SyncedSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

/** #2261: the month start rule follows the budget through its synced preferences. */
class ActuaRepositoryMonthStartSyncTest {
    private val key = SyncedSettings.MONTH_START
    private val calendarMonth = """{"day":1,"adjustment":"none","weekend":["sat","sun"]}"""
    private val payday = """{"day":25,"adjustment":"previousWorkingDay","weekend":["fri","sat"]}"""

    @Test
    fun aChangeHereIsWrittenAndReachesADeviceWithNoHistory() = withRepository { repository ->
        val opened = repository.reconcileSyncedSettings(mapOf(key to calendarMonth), emptyMap())!!
        assertTrue(opened.write.isEmpty() && opened.apply.isEmpty())

        val changed = repository.reconcileSyncedSettings(mapOf(key to payday), opened.base)!!
        assertEquals(mapOf(key to payday), changed.write)

        // The same budget seen by a second device: it still has its own rule and its own last-synced value.
        val other = repository.reconcileSyncedSettings(mapOf(key to calendarMonth), opened.base)!!
        assertEquals(mapOf(key to payday), other.apply)
        assertTrue(other.write.isEmpty())
        val fresh = repository.reconcileSyncedSettings(mapOf(key to calendarMonth), emptyMap())!!
        assertEquals(mapOf(key to payday), fresh.apply)
    }

    private fun withRepository(block: (ActuaRepository) -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val files = BudgetFileManager(context)
        val budget = files.createBudget("Month start ${UUID.randomUUID()}")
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
