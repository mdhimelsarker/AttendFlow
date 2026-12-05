package com.attendflow.app.data.model

data class User(
    val uid: String = "",
    val employeeId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val department: String = "",
    val role: String = "employee",
    val joiningDate: String = "",
    val profileImageUrl: String = "",
    val isFaceRegistered: Boolean = false,
    val faceImageUrl: String = ""
)
