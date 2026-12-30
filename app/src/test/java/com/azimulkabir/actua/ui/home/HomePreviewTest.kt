package com.azimulkabir.actua.ui.home

import com.azimulkabir.actua.data.home.HomeSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomePreviewTest {
    private val all = HomeSection.entries.toList()

    @Test fun `hiding a section makes the preview shorter`() =
        all.forEach { assertTrue(it.name, homePreviewHeight(all - it) < homePreviewHeight(all)) }

    @Test fun `the order does not change the height`() =
        assertEquals(homePreviewHeight(all).value, homePreviewHeight(all.reversed()).value, 0.01f)
}
