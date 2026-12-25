package com.azimulkabir.actua.ui.reports.charts

import org.junit.Assert.assertEquals
import org.junit.Test

class ChartMorphTest {
    @Test fun sameNumberOfPositionsStaysAsItWas() {
        assertEquals(listOf(0.1f, 0.9f), fitSeries(listOf(0.1f, 0.9f), 2, null))
    }

    @Test fun aLongerPeriodStretchesTheOldShape() {
        assertEquals(listOf(0f, 0.25f, 0.5f, 0.75f, 1f), fitSeries(listOf(0f, 0.5f, 1f), 5, null))
    }

    @Test fun aShorterPeriodKeepsBothEnds() {
        assertEquals(listOf(0f, 1f), fitSeries(listOf(0f, 0.2f, 1f), 2, null))
        assertEquals(listOf(1f), fitSeries(listOf(0f, 0.2f, 1f), 1, null))
    }

    @Test fun aNewSliceStartsFromItsOwnPlace() {
        assertEquals(listOf(-90f, 30f, 270f), fitSeries(listOf(-90f, 30f), 3, 270f))
        assertEquals(listOf(-90f), fitSeries(listOf(-90f, 30f), 1, 270f))
    }

    @Test fun nothingBeforeStartsAtZero() {
        assertEquals(listOf(0f, 0f), fitSeries(emptyList(), 2, null))
    }
}
