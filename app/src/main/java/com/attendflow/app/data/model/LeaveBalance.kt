package com.attendflow.app.data.model

data class LeaveBalance(
    val uid: String = "",
    val sickTotal: Int = 10,
    val sickUsed: Int = 0,
    val casualTotal: Int = 12,
    val casualUsed: Int = 0,
    val annualTotal: Int = 15,
    val annualUsed: Int = 0
)
