package com.azimulkabir.actua.ui.navigation

import com.azimulkabir.actua.ui.settings.SettingsPage
import com.azimulkabir.actua.ui.settings.restoredDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ManagePageTest {
    @Test fun everyPageOpensExactlyOnePlace() {
        for (page in ManagePage.entries) {
            assertTrue(page.name, (page.detail == DetailDestination.Main) == (page.settings != null))
        }
        val places = ManagePage.entries.map { it.settings ?: it.detail }
        assertEquals(places.size, places.toSet().size)
    }

    @Test fun everyPageListedInManageCanBeFound() {
        val listed = SettingsPage.entries.filter { it.depth == 1 && it.restoredDestination() == it }
        assertEquals(listed.toSet(), ManagePage.entries.mapNotNull { it.settings }.toSet())
    }
}
