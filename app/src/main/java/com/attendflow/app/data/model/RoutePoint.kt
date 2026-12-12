package com.attendflow.app.data.model

data class RoutePoint(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracy: Float = 0.0f,
    val timestamp: Long = 0L,
    val provider: String = "gps",
    val isMock: Boolean = false
)
