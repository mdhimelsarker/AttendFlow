package com.attendflow.app.data.model

data class Leave(
    val leaveId: String = "",
    val uid: String = "",
    val employeeName: String = "",
    val leaveType: String = "", // Sick, Casual, Annual, Emergency
    val startDate: String = "",
    val endDate: String = "",
    val durationDays: Int = 1,
    val reason: String = "",
    val supportingDocumentRef: String = "", // Storage fullPath
    val supportingDocumentUrl: String = "", // Download URL
    val status: String = "Pending", // Pending, Approved, Rejected, Cancelled
    val appliedAt: String = "",
    val appliedTimestamp: Long = 0L,
    val approverId: String = "",
    val approverName: String = "",
    val decisionComments: String = "",
    val decisionTimestamp: Long = 0L,
    val cancellationRequested: Boolean = false
)
