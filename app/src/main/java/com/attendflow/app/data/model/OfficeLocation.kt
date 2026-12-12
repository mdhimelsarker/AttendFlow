package com.attendflow.app.data.model

data class OfficeLocation(
    val geofenceId: String = "BRAC_UNIVERSITY_MAIN_GEOFENCE",
    val workplaceId: String = "BRAC_UNIVERSITY_MAIN",
    val officeName: String = "BRAC University - Main Campus",
    val address: String = "BRAC University, Merul Badda, Dhaka, Bangladesh",
    val officeLat: Double = 23.774403,
    val officeLng: Double = 90.424728,
    val geofenceRadiusMeters: Double = 150.0,
    val isActive: Boolean = true,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val assignedEmployeeIds: List<String> = emptyList()
)
