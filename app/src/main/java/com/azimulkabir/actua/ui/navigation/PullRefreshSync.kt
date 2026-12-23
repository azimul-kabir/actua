package com.azimulkabir.actua.ui.navigation

import com.azimulkabir.actua.data.sync.SYNC_TRIGGER_AFTER_CHANGE
import com.azimulkabir.actua.data.sync.SYNC_TRIGGER_PULL_REFRESH
import com.azimulkabir.actua.data.sync.SyncRunResult

/**
 * Syncs the budget and, when [syncBanks] is given, then downloads bank transactions and syncs again
 * to upload them.
 *
 * The first sync must come before the bank download: rows another client already imported have to be
 * here for the import to match them, or both clients add their own copy. If it throws or the budget is
 * locked, nothing is downloaded. A budget without a sync target has no other client to wait for.
 */
internal suspend fun runPullRefreshSync(
    syncBudget: suspend (trigger: String) -> SyncRunResult,
    syncBanks: (suspend () -> Unit)?,
): SyncRunResult {
    val budgetSync = syncBudget(SYNC_TRIGGER_PULL_REFRESH)
    if (syncBanks == null || budgetSync == SyncRunResult.EncryptionKeyUnavailable) return budgetSync
    syncBanks()
    return syncBudget(SYNC_TRIGGER_AFTER_CHANGE)
}
