package com.azimulkabir.actua.ui.navigation

import com.azimulkabir.actua.R
import com.azimulkabir.actua.ui.settings.SettingsPage
import com.azimulkabir.actua.ui.settings.settingsParent
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManageSettingTest {
    @Test fun everySwitchAndChoiceInManageIsListed() {
        val source = File("src/main/java/com/azimulkabir/actua/ui/settings/SettingsScreen.kt").readText()
        val shown = Regex("""Settings(?:Toggle|Choice)\(\s*stringResource\(R\.string\.(\w+)\)""")
            .findAll(source).map { it.groupValues[1] }.toSet()
        assertTrue("Found only ${shown.size} settings in the source", shown.size > 40)

        val listed = ManageSetting.entries.map { it.title }.toSet()
        val missing = shown.filterNot { R.string::class.java.getField(it).getInt(null) in listed }
        assertEquals("Add these to ManageSetting, so that search finds them", emptyList<String>(), missing)
    }

    @Test fun everyPageOpenedFromASettingIsReached() {
        val pickers = SettingsPage.entries.filter { it.depth == 3 && it != SettingsPage.CategoryColors }
        assertEquals(pickers.toSet() + SettingsPage.Support, ManageSetting.entries.mapNotNull { it.settings }.toSet())
    }

    @Test fun aSettingsOwnPageBelongsToThePageItIsListedOn() {
        for (setting in ManageSetting.entries) {
            val own = setting.settings?.takeIf { it != SettingsPage.Support } ?: continue
            assertEquals(setting.name, setting.page?.settings, settingsParent(own, SettingsPage.Manage))
        }
    }

    @Test fun noSettingIsListedTwice() {
        val places = ManageSetting.entries.map { it.page to it.title }
        assertEquals(places.size, places.toSet().size)
    }

    @Test fun searchTargetsLeadBackToTheirSetting() {
        for (setting in ManageSetting.entries) assertEquals(setting, ManageSetting.ofSearchTarget(setting.searchTarget))
        for (page in ManagePage.entries) assertNull(ManageSetting.ofSearchTarget(page.name))
    }
}
