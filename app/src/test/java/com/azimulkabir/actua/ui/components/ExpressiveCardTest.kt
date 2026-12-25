package com.azimulkabir.actua.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class ExpressiveCardTest {
    @Test fun aCardWithoutDividersIsOneRow() {
        assertEquals(listOf(CardSpan(0f, 100f)), cardRows(100f, emptyList()))
    }

    @Test fun rowsAreWhatTheGapsLeaveInAnyOrder() {
        assertEquals(
            listOf(CardSpan(0f, 40f), CardSpan(42f, 80f), CardSpan(82f, 120f)),
            cardRows(120f, listOf(CardSpan(80f, 82f), CardSpan(40f, 42f))),
        )
    }

    @Test fun aDividerBesideNothingLeavesNoEmptyRow() {
        assertEquals(
            listOf(CardSpan(2f, 50f)),
            cardRows(52f, listOf(CardSpan(0f, 2f), CardSpan(50f, 52f))),
        )
    }

    @Test fun onlyTheFirstRowOfAGroupHasNoGapAbove() {
        assertEquals(0.dp, expressiveRowGap(GroupPosition.First))
        assertEquals(0.dp, expressiveRowGap(GroupPosition.Only))
        assertEquals(ExpressiveGroupGap, expressiveRowGap(GroupPosition.Middle))
        assertEquals(ExpressiveGroupGap, expressiveRowGap(GroupPosition.Last))
    }
}
