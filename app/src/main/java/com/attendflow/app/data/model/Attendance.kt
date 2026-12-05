package com.attendflow.app.data.model

data class Attendance(
    val attendanceId: String = "",
    val uid: String = "",
    val date: String = "", // yyyy-MM-dd
    val checkInTime: String = "", // HH:mm:ss
    val checkOutTime: String = "", // HH:mm:ss or empty
    val totalWorkingHours: String = "", // e.g. "8 hrs 30 mins"
    val status: String = "Present", // Present / Late
    val checkInLat: Double = 0.0,
    val checkInLng: Double = 0.0,
    val checkOutLat: Double = 0.0,
    val checkOutLng: Double = 0.0
)
