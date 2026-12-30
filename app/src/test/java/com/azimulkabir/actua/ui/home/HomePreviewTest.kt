package com.azimulkabir.actua.ui.home

import androidx.compose.ui.unit.Density
import com.azimulkabir.actua.data.home.HomeSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomePreviewTest {
    private val all = HomeSection.entries.toList()

    private fun height(sections: List<HomeSection>) = with(Density(1.5f)) { homePreviewHeight(sections) }

    @Test fun `hiding a section makes the preview shorter`() =
        all.forEach { assertTrue(it.name, height(all - it) < height(all)) }

    @Test fun `the order does not change the height`() =
        assertEquals(height(all), height(all.reversed()))
}
