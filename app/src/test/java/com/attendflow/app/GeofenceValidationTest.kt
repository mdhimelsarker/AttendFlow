package com.attendflow.app

import com.attendflow.app.data.model.OfficeLocation
import com.attendflow.app.utils.LocationUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeofenceValidationTest {

    @Test
    fun insideWorkplaceGeofence_returnsTrue() {
        val workplace = OfficeLocation(
            workplaceId = "OFFICE_1",
            officeName = "Headquarters",
            officeLat = 37.4220,
            officeLng = -122.0841,
            geofenceRadiusMeters = 100.0
        )

        // Point inside 50m of HQ
        val result = LocationUtils.validateLocationInWorkplaces(
            userLat = 37.4221,
            userLng = -122.0841,
            workplaces = listOf(workplace)
        )

        assertTrue(result.isInside)
        assertEquals("Headquarters", result.closestWorkplace?.officeName)
    }

    @Test
    fun outsideWorkplaceGeofence_returnsFalse() {
        val workplace = OfficeLocation(
            workplaceId = "OFFICE_1",
            officeName = "Headquarters",
            officeLat = 37.4220,
            officeLng = -122.0841,
            geofenceRadiusMeters = 100.0
        )

        // Point ~1km away
        val result = LocationUtils.validateLocationInWorkplaces(
            userLat = 37.4320,
            userLng = -122.0841,
            workplaces = listOf(workplace)
        )

        assertFalse(result.isInside)
        assertTrue(result.distanceMeters > 100.0f)
    }

    @Test
    fun multipleWorkplaces_selectsClosestWorkplace() {
        val office1 = OfficeLocation(
            workplaceId = "OFFICE_1",
            officeName = "Branch A",
            officeLat = 37.4220,
            officeLng = -122.0841,
            geofenceRadiusMeters = 100.0
        )
        val office2 = OfficeLocation(
            workplaceId = "OFFICE_2",
            officeName = "Branch B",
            officeLat = 37.5000,
            officeLng = -122.2000,
            geofenceRadiusMeters = 100.0
        )

        // Point near Branch B
        val result = LocationUtils.validateLocationInWorkplaces(
            userLat = 37.5001,
            userLng = -122.2001,
            workplaces = listOf(office1, office2)
        )

        assertTrue(result.isInside)
        assertEquals("Branch B", result.closestWorkplace?.officeName)
    }
}
