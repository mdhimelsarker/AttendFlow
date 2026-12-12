package com.attendflow.app.data.model

data class UserLocation(
    val uid: String = "",
    val employeeName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracy: Float = 0.0f,
    val speed: Float = 0.0f,
    val timestamp: Long = 0L,
    val provider: String = "gps",
    val trackingStatus: String = "Tracking Inactive", // Tracking Active, Tracking Inactive, Permission Denied, Location Unavailable
    val isMock: Boolean = false,
    val activeFieldWorkId: String = ""
)
