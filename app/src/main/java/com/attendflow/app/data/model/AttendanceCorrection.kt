package com.attendflow.app.data.model

data class AttendanceCorrection(
    val requestId: String = "",
    val attendanceId: String = "",
    val uid: String = "",
    val employeeName: String = "",
    val date: String = "",
    val currentCheckIn: String = "",
    val currentCheckOut: String = "",
    val requestedCheckIn: String = "",
    val requestedCheckOut: String = "",
    val reason: String = "",
    val status: String = "Pending", // Pending / Approved / Rejected
    val requestedAt: Long = System.currentTimeMillis()
)
