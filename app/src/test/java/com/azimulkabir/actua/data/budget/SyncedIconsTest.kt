package com.azimulkabir.actua.data.budget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyncedIconsTest {
    @Test fun parsesEmojiLucideAndSymbolKeys() {
        assertEquals("emoji:🏠", SyncedIcons.parse("""{"icon":"emoji:🏠"}"""))
        assertEquals("lucide:house", SyncedIcons.parse("""{"icon":"lucide:house"}"""))
        assertEquals("symbol:house.fill", SyncedIcons.parse("""{"icon":"symbol:house.fill","color":"3478F6"}"""))
    }

    @Test fun ignoresClearedMalformedAndForeignRows() {
        assertNull(SyncedIcons.parse(null))
        assertNull(SyncedIcons.parse("not json"))
        assertNull(SyncedIcons.parse("{}"))
        assertNull(SyncedIcons.parse("""{"icon":""}"""))
        assertNull(SyncedIcons.parse("""{"icon":"🏠"}"""))
        assertNull(SyncedIcons.parse("""{"color":"3478F6"}"""))
    }

    @Test fun encodeSetsTheIconAndKeepsOtherFields() {
        assertEquals("""{"icon":"emoji:🏠"}""", SyncedIcons.encode(null, "emoji:🏠"))
        val updated = SyncedIcons.encode("""{"icon":"emoji:🏠","color":"3478F6"}""", "lucide:car")!!
        assertEquals("lucide:car", SyncedIcons.parse(updated))
        assertEquals(true, updated.contains(""""color":"3478F6""""))
    }

    @Test fun clearingDropsTheIconAndEmptiesTheRowWhenNothingElseIsLeft() {
        assertNull(SyncedIcons.encode("""{"icon":"emoji:🏠"}""", null))
        assertNull(SyncedIcons.encode(null, null))
        assertEquals("""{"color":"3478F6"}""", SyncedIcons.encode("""{"icon":"emoji:🏠","color":"3478F6"}""", null))
    }
}
