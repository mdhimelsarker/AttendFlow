package com.attendflow.app.data.model

data class FieldWork(
    val fieldWorkId: String = "",
    val uid: String = "",
    val employeeName: String = "",
    val assignmentId: String = "",
    val taskTitle: String = "",
    val taskDescription: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val startTimestamp: Long = 0L,
    val endTimestamp: Long = 0L,
    val startLat: Double = 0.0,
    val startLng: Double = 0.0,
    val endLat: Double = 0.0,
    val endLng: Double = 0.0,
    val duration: String = "",
    val status: String = "Active", // Active, Completed
    val routeCoordinates: List<RoutePoint> = listOf()
)
