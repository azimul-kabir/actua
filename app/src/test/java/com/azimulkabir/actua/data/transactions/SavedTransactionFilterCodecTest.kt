package com.azimulkabir.actua.data.transactions

import com.azimulkabir.actua.model.TransactionStatusFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedTransactionFilterCodecTest {
    private val filters = listOf(
        SavedTransactionFilter("a", "Tax 2026", "#tax2026", TransactionStatusFilter.CLEARED),
        SavedTransactionFilter("b", "To sort", "", TransactionStatusFilter.UNCATEGORIZED),
    )

    @Test fun round_trips_in_order() {
        assertEquals(filters, SavedTransactionFilterCodec.decode(SavedTransactionFilterCodec.encode(filters)))
    }

    @Test fun empty_or_unreadable_payloads_decode_to_nothing() {
        assertTrue(SavedTransactionFilterCodec.decode(null).isEmpty())
        assertTrue(SavedTransactionFilterCodec.decode("").isEmpty())
        assertTrue(SavedTransactionFilterCodec.decode("not json").isEmpty())
        assertTrue(SavedTransactionFilterCodec.decode("{\"version\":1}").isEmpty())
    }

    @Test fun unknown_status_falls_back_to_all_and_incomplete_entries_are_dropped() {
        val raw = """{"version":1,"filters":[
            {"id":"a","name":"Old","search":"x","status":"FUTURE_STATUS"},
            {"id":"","name":"No id","search":"","status":"ALL"},
            {"id":"c","name":"  ","search":"","status":"ALL"}]}"""
        assertEquals(
            listOf(SavedTransactionFilter("a", "Old", "x", TransactionStatusFilter.ALL)),
            SavedTransactionFilterCodec.decode(raw),
        )
    }
}
