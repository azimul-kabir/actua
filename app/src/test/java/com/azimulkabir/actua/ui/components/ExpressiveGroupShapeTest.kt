package com.azimulkabir.actua.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class ExpressiveGroupShapeTest {
    private fun corners(position: GroupPosition, active: Boolean = false) =
        expressiveGroupCorners(position, active, outer = 24.dp, inner = 6.dp)

    @Test fun onlyTheOutsideOfAGroupIsFullyRounded() {
        assertEquals(GroupCorners(top = 24.dp, bottom = 6.dp), corners(GroupPosition.First))
        assertEquals(GroupCorners(top = 6.dp, bottom = 6.dp), corners(GroupPosition.Middle))
        assertEquals(GroupCorners(top = 6.dp, bottom = 24.dp), corners(GroupPosition.Last))
        assertEquals(GroupCorners(top = 24.dp, bottom = 24.dp), corners(GroupPosition.Only))
    }

    @Test fun anActiveRowIsRoundedAllRoundWhereverItIs() {
        GroupPosition.entries.forEach {
            assertEquals(GroupCorners(top = 24.dp, bottom = 24.dp), corners(it, active = true))
        }
    }
}
