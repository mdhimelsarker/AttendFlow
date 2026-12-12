package com.attendflow.app.data.model

data class Attendance(
    val attendanceId: String = "",
    val uid: String = "",
    val date: String = "", // yyyy-MM-dd
    val checkInTime: String = "", // HH:mm:ss
    val checkOutTime: String = "", // HH:mm:ss or empty
    val checkInTimestamp: Long = 0L,
    val checkOutTimestamp: Long = 0L,
    val totalWorkingHours: String = "", // e.g. "8 hrs 30 mins"
    val overtimeHours: String = "0 hrs 0 mins",
    val status: String = "Present", // Present / Late / Half-Day / Absent
    val isLate: Boolean = false,
    val isEarlyDeparture: Boolean = false,
    val checkInLat: Double = 0.0,
    val checkInLng: Double = 0.0,
    val checkInAccuracy: Float = 0.0f,
    val checkOutLat: Double = 0.0,
    val checkOutLng: Double = 0.0,
    val checkOutAccuracy: Float = 0.0f,
    val workplaceId: String = "",
    val workplaceName: String = "",
    val faceVerified: Boolean = false,
    val faceVerificationRef: String = ""
)
