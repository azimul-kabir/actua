package com.azimulkabir.actua.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DigitCenteringTest {
    @Test fun onlySignsAndroidsFontMayLackAreMeasured() {
        listOf("−1,234.50", "$9.00", "€9,00", "£9", "Kč 9", "CHF 9").forEach { assertFalse(it, mayUseFallbackFont(it)) }
        listOf("−66,265.50৳", "₹9", "د.إ 9", "₡9").forEach { assertTrue(it, mayUseFallbackFont(it)) }
    }
}
