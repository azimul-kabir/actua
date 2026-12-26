package com.azimulkabir.actua.ui.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class InsetShapeTest {
    @Test
    fun `the outline is inset from both sides but keeps the height`() {
        val outline = InsetShape(RectangleShape, 16.dp).createOutline(Size(400f, 60f), LayoutDirection.Ltr, Density(2f))

        assertEquals(Rect(32f, 0f, 368f, 60f), (outline as Outline.Rectangle).rect)
    }

    @Test
    fun `a top inset leaves out the gap above the row`() {
        val outline = InsetShape(RectangleShape, 16.dp, 2.dp)
            .createOutline(Size(400f, 64f), LayoutDirection.Ltr, Density(2f))

        assertEquals(Rect(32f, 4f, 368f, 64f), (outline as Outline.Rectangle).rect)
    }
}
