package com.azimulkabir.actua.data.location

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class LocationUtilsTest {
    @Test fun `haversine matches known distances`() {
        val landmarks = LocationUtils.distanceMeters(
            Coordinates(-33.8568, 151.2153), Coordinates(-33.8523, 151.2108),
        )
        assertEquals(650.42, landmarks, 1.0)
        assertEquals(111_194.93, LocationUtils.distanceMeters(Coordinates(0.0, 0.0), Coordinates(1.0, 0.0)), 1.0)
        assertEquals(0.0, LocationUtils.distanceMeters(Coordinates(10.0, 10.0), Coordinates(10.0, 10.0)), 0.0)
    }

    @Test fun `validates upstream coordinate ranges`() {
        assertTrue(LocationUtils.isValid(-90.0, 180.0))
        assertFalse(LocationUtils.isValid(90.1, 0.0))
        assertFalse(LocationUtils.isValid(0.0, Double.NaN))
    }

    @Test fun `deduplicates same payee locations within 500 metres`() {
        val here = Coordinates(0.0, 0.0)
        val near = PayeeLocation("near", "p", 0.001, 0.0, 1)
        val far = PayeeLocation("far", "p", 0.04, 0.0, 2)
        assertTrue(LocationUtils.shouldRecord(here, emptyList()))
        assertTrue(LocationUtils.shouldRecord(here, listOf(far)))
        assertFalse(LocationUtils.shouldRecord(here, listOf(near, far)))
    }

    @Test fun `formats distance like Actual`() {
        assertEquals("328ft | 100m", LocationUtils.formatDistance(100.0))
    }

    @Test fun `copied coordinates use a decimal point in every language`() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("51.507351, -0.127758", LocationUtils.clipboardText(51.5073509, -0.1277583))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test fun `reads coordinates typed or pasted from a map app`() {
        val expected = Coordinates(51.5073509, -0.1277583)
        listOf(
            "51.5073509, -0.1277583", " 51.5073509,-0.1277583 ", "51.5073509 -0.1277583",
            "(51.5073509, -0.1277583)", "51.5073509; \u22120.1277583",
        ).forEach { assertEquals(it, expected, LocationUtils.parseCoordinates(it)) }
    }

    @Test fun `rejects text that is not a valid coordinate pair`() {
        listOf("", "51.5", "51.5, ", "51,5, -0,12", "91, 0", "0, 181", "NaN, 0", "51.5, -0.12, 3", "here, there")
            .forEach { assertEquals(it, null, LocationUtils.parseCoordinates(it)) }
    }
}
