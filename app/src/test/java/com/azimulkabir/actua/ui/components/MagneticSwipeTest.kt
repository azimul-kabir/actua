package com.azimulkabir.actua.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MagneticSwipeTest {
    @Test fun `a held row moves less than the finger and a free one moves with it`() {
        assertTrue(magneticOffset(60f, detached = false) in 1f..40f)
        assertEquals(-magneticOffset(60f, detached = false), magneticOffset(-60f, detached = false), 0f)
        assertEquals(120f, magneticOffset(120f, detached = true), 0f)
        assertEquals(-120f, magneticOffset(-120f, detached = true), 0f)
    }

    @Test fun `a row comes loose at the detach distance in either direction`() {
        assertFalse(isSwipeDetached(99f, wasDetached = false, detachDistance = 100f))
        assertTrue(isSwipeDetached(100f, wasDetached = false, detachDistance = 100f))
        assertTrue(isSwipeDetached(-100f, wasDetached = false, detachDistance = 100f))
    }

    @Test fun `a free row sticks again only closer in than it came loose`() {
        assertTrue(isSwipeDetached(90f, wasDetached = true, detachDistance = 100f))
        assertFalse(isSwipeDetached(50f, wasDetached = true, detachDistance = 100f))
        assertFalse(isSwipeDetached(0f, wasDetached = true, detachDistance = 100f))
    }
}
