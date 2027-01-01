package com.azimulkabir.actua.ui.navigation

import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.data.preferences.DisplaySize
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationRailTest {
    @Test fun tabletsAndUnfoldedFoldablesHaveRoomForTheRail() {
        assertTrue(fitsNavigationRail(800.dp, 1280.dp))
        assertTrue(fitsNavigationRail(1280.dp, 800.dp))
        assertTrue(fitsNavigationRail(673.dp, 841.dp))
    }

    @Test fun onlyWideWindowsShowTwoPanes() {
        assertTrue(fitsTwoPanes(1280.dp, 800.dp))
        assertTrue(fitsTwoPanes(841.dp, 673.dp))
        assertFalse(fitsTwoPanes(673.dp, 841.dp))
        assertFalse(fitsTwoPanes(891.dp, 411.dp))
    }

    @Test fun phonesKeepTheBarHoweverTheyAreHeld() {
        assertFalse(fitsNavigationRail(411.dp, 891.dp))
        assertFalse(fitsNavigationRail(891.dp, 411.dp))
        assertFalse(fitsNavigationRail(599.dp, 960.dp))
    }

    @Test fun theDisplaySizeNeverChangesTheLayout() {
        for (phoneDensity in 160..640) {
            for (limit in listOf(600, 840)) {
                val atLimit = (limit * phoneDensity + 159) / 160
                for (size in DisplaySize.entries) {
                    val density = size.phoneDensity(size.scaledDensity(phoneDensity), phoneDensity)
                    val message = "$size at $phoneDensity dpi, $limit dp"
                    assertTrue(message, layoutLength(atLimit, density) >= limit.dp)
                    assertFalse(message, layoutLength(atLimit - 1, density) >= limit.dp)
                }
            }
        }
    }

    @Test fun aWindowExactlyAtTheLimitKeepsTheRailAtEveryDisplaySize() {
        // 1080 px at 288 dpi is 600 dp. At 85% the density is rounded from 244.8 to 245.
        for (size in DisplaySize.entries) {
            val width = layoutLength(1080, size.phoneDensity(size.scaledDensity(288), 288))
            assertTrue("$size", fitsNavigationRail(width, 960.dp))
        }
    }

    @Test fun managePagesOpenBesideManageButTheEditorFillsTheWindow() {
        assertTrue(opensBesideManage(DetailDestination.Schedules))
        assertTrue(opensBesideManage(DetailDestination.Rules))
        assertFalse(opensBesideManage(DetailDestination.EditTransaction))
        assertFalse(opensBesideManage(DetailDestination.Search))
        assertFalse(opensBesideManage(DetailDestination.Main))
    }
}
