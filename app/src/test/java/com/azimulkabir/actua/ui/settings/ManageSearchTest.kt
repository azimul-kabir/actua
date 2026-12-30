package com.azimulkabir.actua.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class ManageSearchTest {
    private val entries = listOf(
        ManageEntry("Scheduled transactions", "Repeating payments and income", null) {},
        ManageEntry("Privacy & security", "App lock and hidden amounts", null) {},
        ManageEntry("Transactions & accounts", "Default account and swipe actions", null) {},
        ManageEntry("Vibration", "On calculator keys", null, onOpen = null),
    )

    private fun find(search: String) = findManageEntries(entries, search).map { it.title }

    @Test fun `the title that starts with the text comes first`() =
        assertEquals(listOf("Transactions & accounts", "Scheduled transactions"), find("trans"))

    @Test fun `a description can match`() = assertEquals(listOf("Privacy & security"), find("LOCK"))

    @Test fun `words can be split between title and description`() =
        assertEquals(listOf("Transactions & accounts"), find("swipe transactions"))

    @Test fun `every word has to match`() = assertEquals(emptyList<String>(), find("vibration lock"))

    @Test fun `the page a setting is on is shown but not searched`() {
        val size = ManageEntry("Display size", "Scales text", null, place = "Appearance") {}
        assertEquals("Appearance · Scales text", size.detail)
        assertEquals(listOf(size), findManageEntries(listOf(size), "display size"))
        assertEquals(emptyList<ManageEntry>(), findManageEntries(listOf(size), "appearance"))
    }
}
