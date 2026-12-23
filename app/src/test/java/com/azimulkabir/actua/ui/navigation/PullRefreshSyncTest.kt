package com.azimulkabir.actua.ui.navigation

import com.azimulkabir.actua.data.sync.SYNC_TRIGGER_AFTER_CHANGE
import com.azimulkabir.actua.data.sync.SYNC_TRIGGER_PULL_REFRESH
import com.azimulkabir.actua.data.sync.SyncOutcome
import com.azimulkabir.actua.data.sync.SyncRunResult
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

class PullRefreshSyncTest {
    private val steps = mutableListOf<String>()
    private val success = SyncRunResult.Success(
        SyncOutcome(sentMessages = 0, receivedMessages = 0, attempts = 1, timestamp = "2026-12-01T00:00:00Z"),
        postedSchedules = 0,
    )

    @Test
    fun budgetSyncsBeforeTheBankDownloadAndAgainAfterIt() {
        assertSame(success, refresh { success })

        assertEquals(listOf(SYNC_TRIGGER_PULL_REFRESH, BANKS, SYNC_TRIGGER_AFTER_CHANGE), steps)
    }

    @Test
    fun failedBudgetSyncDownloadsNothingFromTheBank() {
        assertThrows(IOException::class.java) { refresh { throw IOException("offline") } }

        assertEquals(listOf(SYNC_TRIGGER_PULL_REFRESH), steps)
    }

    @Test
    fun lockedBudgetDownloadsNothingFromTheBank() {
        assertEquals(
            SyncRunResult.EncryptionKeyUnavailable,
            refresh { SyncRunResult.EncryptionKeyUnavailable },
        )

        assertEquals(listOf(SYNC_TRIGGER_PULL_REFRESH), steps)
    }

    @Test
    fun budgetWithoutASyncTargetStillDownloadsFromTheBank() {
        assertEquals(SyncRunResult.NotConfigured, refresh { SyncRunResult.NotConfigured })

        assertEquals(listOf(SYNC_TRIGGER_PULL_REFRESH, BANKS, SYNC_TRIGGER_AFTER_CHANGE), steps)
    }

    @Test
    fun failedUploadAfterTheBankDownloadIsReported() {
        assertThrows(IOException::class.java) {
            refresh { trigger -> if (trigger == SYNC_TRIGGER_AFTER_CHANGE) throw IOException("offline") else success }
        }

        assertEquals(listOf(SYNC_TRIGGER_PULL_REFRESH, BANKS, SYNC_TRIGGER_AFTER_CHANGE), steps)
    }

    @Test
    fun withoutLinkedAccountsTheBudgetSyncsOnce() {
        assertSame(success, refresh(banks = false) { success })

        assertEquals(listOf(SYNC_TRIGGER_PULL_REFRESH), steps)
    }

    private fun refresh(banks: Boolean = true, budget: (String) -> SyncRunResult): SyncRunResult = runBlocking {
        runPullRefreshSync(
            syncBudget = { trigger -> steps += trigger; budget(trigger) },
            syncBanks = if (banks) ({ steps += BANKS }) else null,
        )
    }

    private companion object {
        const val BANKS = "banks"
    }
}
