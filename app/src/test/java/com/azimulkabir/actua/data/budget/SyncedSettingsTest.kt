package com.azimulkabir.actua.data.budget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncedSettingsTest {
    private val key = SyncedSettings.SHOW_BALANCE_PILLS

    private fun plan(local: String, base: String?, remote: String?) = SyncedSettings.plan(
        mapOf(key to local), listOfNotNull(base?.let { key to it }).toMap(), listOfNotNull(remote?.let { key to it }).toMap(),
    )

    @Test fun aMissingRowIsNotWrittenUntilTheSettingChanges() {
        val first = plan("false", null, null)
        assertTrue(first.write.isEmpty() && first.apply.isEmpty())
        assertEquals(mapOf(key to "false"), first.base)

        val unchanged = plan("false", "false", null)
        assertTrue(unchanged.write.isEmpty() && unchanged.apply.isEmpty())

        val changed = plan("true", "false", null)
        assertEquals(mapOf(key to "true"), changed.write)
        assertEquals(mapOf(key to "true"), changed.base)
    }

    @Test fun aSettingWithNoHistoryTakesTheSyncedValue() {
        val plan = plan("true", null, "false")
        assertEquals(mapOf(key to "false"), plan.apply)
        assertTrue(plan.write.isEmpty())
    }

    @Test fun aLocalChangeIsWritten() {
        val plan = plan("false", "true", "true")
        assertEquals(mapOf(key to "false"), plan.write)
        assertTrue(plan.apply.isEmpty())
    }

    @Test fun aRemoteChangeIsApplied() {
        val plan = plan("true", "true", "false")
        assertEquals(mapOf(key to "false"), plan.apply)
        assertEquals(mapOf(key to "false"), plan.base)
        assertTrue(plan.write.isEmpty())
    }

    @Test fun whenBothChangedThisDeviceWins() {
        // Base true; this device now false; another device wrote an unrelated change back and forth.
        val plan = plan("false", "true", "true")
        assertEquals(mapOf(key to "false"), plan.write)
        val remoteToo = SyncedSettings.plan(mapOf(key to "true"), mapOf(key to "false"), mapOf(key to "true"))
        assertTrue(remoteToo.write.isEmpty() && remoteToo.apply.isEmpty())
    }

    @Test fun agreementChangesNothing() {
        val plan = plan("true", "false", "true")
        assertTrue(plan.write.isEmpty() && plan.apply.isEmpty())
        assertEquals(mapOf(key to "true"), plan.base)
    }

    @Test fun ignoresRowsThatAreNotBooleans() {
        val plan = plan("true", "true", "maybe")
        assertTrue(plan.write.isEmpty() && plan.apply.isEmpty())
    }
}
