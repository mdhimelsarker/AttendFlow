package com.attendflow.app.data.model

data class FieldWorkAssignment(
    val assignmentId: String = "",
    val assignedToUid: String = "",
    val assignedToName: String = "",
    val assignedByUid: String = "",
    val taskTitle: String = "",
    val taskDescription: String = "",
    val status: String = "Pending", // Pending, Active, Completed, Cancelled
    val createdAt: Long = 0L
)
