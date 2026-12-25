package com.azimulkabir.actua.ui.navigation

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TabWidthsTest {
    @Test
    fun fourTabsKeepTheirLabelsOnAPhone() {
        assertEquals(TabLabels.All, tabWidths(411.dp, 4, hasButton = true, showLabels = true, fontScale = 1f).labels)
    }

    @Test
    fun onlyTheOpenTabIsLabelledWithFiveTabsOrLargeText() {
        val five = tabWidths(411.dp, 5, hasButton = true, showLabels = true, fontScale = 1f)
        assertEquals(TabLabels.OpenTabOnly, five.labels)
        assertTrue(five.open > five.closed)
        assertEquals(TabLabels.OpenTabOnly, tabWidths(360.dp, 4, hasButton = true, showLabels = true, fontScale = 1.3f).labels)
    }

    @Test
    fun labelsStayOffWhenTheUserTurnedThemOff() {
        assertEquals(TabLabels.None, tabWidths(411.dp, 3, hasButton = true, showLabels = false, fontScale = 1f).labels)
    }

    @Test
    fun twoToFiveTabsAndTheButtonFitA320DpScreen() {
        for (tabs in 2..5) for (labels in listOf(true, false)) for (scale in listOf(1f, 1.3f)) {
            val widths = tabWidths(320.dp, tabs, hasButton = true, showLabels = labels, fontScale = scale)
            assertTrue("$tabs tabs are at least 48 dp wide", minOf(widths.closed, widths.open) >= 48.dp)
            val bar: Dp = widths.total(tabs) + (widths.sideMargin + widths.edgePadding) * 2 + 64.dp
            assertTrue("$tabs tabs take $bar", bar <= 320.01.dp)
        }
    }
}
