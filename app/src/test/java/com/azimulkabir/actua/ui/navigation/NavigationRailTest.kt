package com.azimulkabir.actua.ui.navigation

import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.data.preferences.DisplaySize
import org.junit.Assert.assertEquals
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

    @Test fun aSmallerDisplaySizeDoesNotMakeAWindowCountAsLarger() {
        // 540 dp wide at 100% measures 635 dp at 85%.
        assertEquals(540f, layoutLength((540 / 0.85f).dp, DisplaySize.Smaller).value, 0.01f)
        assertEquals(540f, layoutLength(540.dp, DisplaySize.Default).value, 0.01f)
    }

    @Test fun aLargerDisplaySizeCountsTheRoomItTakes() {
        // 620 dp wide at 100% measures 564 dp at 110%, too little for the rail.
        assertEquals(620 / 1.1f, layoutLength((620 / 1.1f).dp, DisplaySize.Large).value, 0.01f)
    }

    @Test fun managePagesOpenBesideManageButTheEditorFillsTheWindow() {
        assertTrue(opensBesideManage(DetailDestination.Schedules))
        assertTrue(opensBesideManage(DetailDestination.Rules))
        assertFalse(opensBesideManage(DetailDestination.EditTransaction))
        assertFalse(opensBesideManage(DetailDestination.PurchaseCheck))
        assertFalse(opensBesideManage(DetailDestination.Search))
        assertFalse(opensBesideManage(DetailDestination.Main))
    }
}
