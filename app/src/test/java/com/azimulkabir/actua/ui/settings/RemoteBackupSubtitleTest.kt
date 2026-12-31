package com.azimulkabir.actua.ui.settings

import com.azimulkabir.actua.data.budget.backup.EncryptedBackupPipeline
import com.azimulkabir.actua.data.budget.backup.RemoteBackupItem
import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.DateFormat
import java.time.Instant
import java.util.Date

class RemoteBackupSubtitleTest {
    private fun backup(name: String, modified: String? = null) = RemoteBackupItem(
        id = name, name = name, budgetId = "budget-1", budgetName = "Test budget",
        sizeBytes = 2048, modifiedTime = modified, isEncrypted = true,
    )

    private fun shown(date: Instant) = DateFormat.getDateTimeInstance().format(Date.from(date))

    @Test fun showsTheDateInTheFileName() {
        val made = requireNotNull(EncryptedBackupPipeline.parseBackupDate("2026-11-01_10-30-00"))

        assertEquals(
            "${shown(made)} • 2 KB",
            remoteBackupSubtitle(backup("2026-11-01_10-30-00.actuabkp", "2026-11-05T08:00:00Z")),
        )
    }

    @Test fun showsTheReportedTimeWhenTheNameHasNoDate() {
        assertEquals(
            "${shown(Instant.parse("2026-11-05T08:00:00Z"))} • 2 KB",
            remoteBackupSubtitle(backup("copy.actuabkp", "2026-11-05T08:00:00Z")),
        )
    }

    @Test fun showsTheFileNameWhenThereIsNoDateAtAll() {
        assertEquals("copy.actuabkp • 2 KB", remoteBackupSubtitle(backup("copy.actuabkp")))
    }
}
