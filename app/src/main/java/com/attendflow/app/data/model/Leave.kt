package com.attendflow.app.data.model

data class Leave(
    val leaveId: String = "",
    val uid: String = "",
    val employeeName: String = "",
    val leaveType: String = "", // Sick, Casual, Annual, Emergency
    val startDate: String = "",
    val endDate: String = "",
    val reason: String = "",
    val status: String = "Pending", // Pending, Approved, Rejected
    val appliedAt: String = ""
)
