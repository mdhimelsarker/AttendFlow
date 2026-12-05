package com.attendflow.app.data.model

data class OfficeLocation(
    val officeLat: Double = 37.4220,
    val officeLng: Double = -122.0841,
    val geofenceRadiusMeters: Double = 100.0,
    val officeName: String = "Main Office"
)
