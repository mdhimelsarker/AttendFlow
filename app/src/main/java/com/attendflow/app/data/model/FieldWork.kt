package com.attendflow.app.data.model

data class FieldWork(
    val fieldWorkId: String = "",
    val uid: String = "",
    val taskDescription: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val duration: String = "",
    val status: String = "Active", // Active, Completed
    val routeCoordinates: List<RoutePoint> = listOf()
)
