package com.attendflow.app.data.model

data class ShiftConfig(
    val shiftName: String = "Standard Shift",
    val startTime: String = "09:00:00", // HH:mm:ss
    val endTime: String = "17:00:00", // HH:mm:ss
    val gracePeriodMinutes: Int = 15,
    val halfDayThresholdHours: Double = 4.0,
    val standardWorkingHours: Double = 8.0
)
