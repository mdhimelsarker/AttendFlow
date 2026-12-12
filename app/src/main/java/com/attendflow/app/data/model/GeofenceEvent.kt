package com.attendflow.app.data.model

data class GeofenceEvent(
    val eventId: String = "",
    val uid: String = "",
    val geofenceId: String = "",
    val workplaceName: String = "",
    val eventType: String = "", // ENTER or EXIT
    val timestamp: Long = System.currentTimeMillis(),
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)
