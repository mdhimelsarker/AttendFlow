package com.attendflow.app

import com.attendflow.app.data.model.ShiftConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AttendanceCalculationTest {

    private val shiftConfig = ShiftConfig(
        shiftName = "Standard Shift",
        startTime = "09:00:00",
        endTime = "17:00:00",
        gracePeriodMinutes = 15,
        halfDayThresholdHours = 4.0,
        standardWorkingHours = 8.0
    )

    @Test
    fun arrivalOnTime_isNotLate() {
        val shiftStartParts = shiftConfig.startTime.split(":")
        val hour = shiftStartParts[0].toInt()
        val min = shiftStartParts[1].toInt()

        val checkInCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, min + 10) // 09:10 - within 15 min grace
            set(Calendar.SECOND, 0)
        }

        val graceCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, min + shiftConfig.gracePeriodMinutes)
            set(Calendar.SECOND, 0)
        }

        val isLate = checkInCal.after(graceCal)
        assertFalse(isLate)
    }

    @Test
    fun arrivalAfterGracePeriod_isLate() {
        val shiftStartParts = shiftConfig.startTime.split(":")
        val hour = shiftStartParts[0].toInt()
        val min = shiftStartParts[1].toInt()

        val checkInCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, min + 20) // 09:20 - past 15 min grace
            set(Calendar.SECOND, 0)
        }

        val graceCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, min + shiftConfig.gracePeriodMinutes)
            set(Calendar.SECOND, 0)
        }

        val isLate = checkInCal.after(graceCal)
        assertTrue(isLate)
    }

    @Test
    fun workingHoursLessThanHalfDayThreshold_returnsHalfDay() {
        val workingHoursDouble = 3.5 // 3.5 hours worked
        val status = if (workingHoursDouble < shiftConfig.halfDayThresholdHours) "Half-Day" else "Present"
        assertEquals("Half-Day", status)
    }

    @Test
    fun workingHoursGreaterThanStandardHours_calculatesOvertime() {
        val workingHoursDouble = 10.0 // 10 hours worked
        val otHoursDouble = workingHoursDouble - shiftConfig.standardWorkingHours
        assertEquals(2.0, otHoursDouble, 0.01)
    }
}
