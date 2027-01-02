package com.azimulkabir.actua.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.UUID

class CleanupGroupIdsTest {
    @Test fun uuidV5MatchesTheRfcExample() {
        val dns = UUID.fromString("6ba7b810-9dad-11d1-80b4-00c04fd430c8")
        assertEquals("2ed6657d-e927-568b-95e1-2665a8aea6a2", CleanupGroupIds.uuidV5(dns, "www.example.com"))
    }

    @Test fun theSameNameAlwaysGetsTheSameId() {
        assertEquals("9ea6fe26-a585-561a-a18b-e856fb8db8ac", CleanupGroupIds.newId("Vacation Fund", emptySet()))
        assertEquals("9ea6fe26-a585-561a-a18b-e856fb8db8ac", CleanupGroupIds.newId("  vacation fund ", emptySet()))
        assertEquals("ac736828-d8ef-5bba-8416-89e6c97b64c2", CleanupGroupIds.newId("Été", emptySet()))
    }

    @Test fun aTakenIdIsNotReused() {
        assertNotEquals("9ea6fe26-a585-561a-a18b-e856fb8db8ac", CleanupGroupIds.newId("Vacation Fund", setOf("9ea6fe26-a585-561a-a18b-e856fb8db8ac")))
    }
}
