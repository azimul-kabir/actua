package com.azimulkabir.actua.ui.navigation

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TabWidthsTest {
    @Test
    fun onlyTheOpenTabIsLabelledForAnyNumberOfTabs() {
        for (tabs in 2..5) {
            val widths = tabWidths(411.dp, tabs, hasButton = true, showLabels = true)
            assertEquals(TabLabels.OpenTabOnly, widths.labels)
            assertTrue("the open one of $tabs tabs is wider", widths.open > widths.closed)
        }
    }

    @Test
    fun labelsStayOffWhenTheUserTurnedThemOff() {
        assertEquals(TabLabels.None, tabWidths(411.dp, 3, hasButton = true, showLabels = false).labels)
    }

    @Test
    fun twoToFiveTabsAndTheButtonFitA320DpScreen() {
        for (tabs in 2..5) for (labels in listOf(true, false)) {
            val widths = tabWidths(320.dp, tabs, hasButton = true, showLabels = labels)
            assertTrue("$tabs tabs are at least 48 dp wide", minOf(widths.closed, widths.open) >= 48.dp)
            val bar: Dp = widths.total(tabs) + (widths.sideMargin + widths.edgePadding) * 2 + 64.dp
            assertTrue("$tabs tabs take $bar", bar <= 320.01.dp)
        }
    }
}
