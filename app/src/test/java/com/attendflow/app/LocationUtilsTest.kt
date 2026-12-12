package com.attendflow.app

import com.attendflow.app.utils.LocationUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationUtilsTest {

    @Test
    fun calculateDistance_samePoint_returnsZero() {
        val distance = LocationUtils.calculateDistance(37.4220, -122.0841, 37.4220, -122.0841)
        assertEquals(0.0f, distance, 0.01f)
    }

    @Test
    fun calculateDistance_differentPoints_returnsNonZero() {
        val distance = LocationUtils.calculateDistance(37.4220, -122.0841, 37.4230, -122.0841)
        assertTrue(distance > 100.0f)
    }
}
