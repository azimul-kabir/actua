package com.azimulkabir.actua.data.bank

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MergedNotesTest {
    private fun merge(original: String?, bank: String?, append: Boolean) =
        BankSyncService.mergedNotes(original, bank, append)

    @Test fun `without the setting only empty notes are filled, as in Actual`() {
        assertEquals("COFFEE", merge(null, "COFFEE", append = false))
        assertEquals("#sam", merge("#sam", "COFFEE", append = false))
    }

    @Test fun `with the setting the bank text follows existing notes`() {
        assertEquals("#sam · COFFEE", merge("#sam", "COFFEE", append = true))
        assertEquals("Sam: Chase · COFFEE", merge("Sam: Chase ", "COFFEE", append = true))
    }

    @Test fun `a repeated sync does not add the bank text again`() {
        assertEquals("#sam · COFFEE", merge("#sam · COFFEE", "COFFEE", append = true))
    }

    @Test fun `blank or missing bank notes leave the notes alone`() {
        assertEquals("#sam", merge("#sam", null, append = true))
        assertEquals("#sam", merge("#sam", " ", append = true))
        assertNull(merge(null, null, append = true))
    }

    @Test fun `blank existing notes take the bank text`() {
        assertEquals("COFFEE", merge("", "COFFEE", append = true))
    }

    @Test fun `the setting is off by default and stored under its own preference`() {
        assertEquals(false, BankSyncFlag.AppendNotes.default)
        assertEquals("actuali:sync-append-notes-acct-1", BankSyncFlag.AppendNotes.preferenceId("acct-1"))
    }
}
