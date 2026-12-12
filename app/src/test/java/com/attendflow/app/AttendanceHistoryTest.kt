package com.attendflow.app

import com.attendflow.app.data.model.Attendance
import org.junit.Assert.assertEquals
import org.junit.Test

class AttendanceHistoryTest {

    @Test
    fun attendanceSummary_calculatesCorrectCounts() {
        val list = listOf(
            Attendance(status = "Present", isLate = false),
            Attendance(status = "Late", isLate = true),
            Attendance(status = "Half-Day", isLate = false),
            Attendance(status = "Present", isLate = false)
        )

        val present = list.count { it.status.equals("Present", ignoreCase = true) || it.status.equals("Late", ignoreCase = true) }
        val late = list.count { it.isLate || it.status.equals("Late", ignoreCase = true) }
        val halfDay = list.count { it.status.equals("Half-Day", ignoreCase = true) }

        assertEquals(3, present)
        assertEquals(1, late)
        assertEquals(1, halfDay)
    }

    @Test
    fun attendanceDetails_displayInformationFormat() {
        val item = Attendance(
            date = "2023-10-25",
            checkInTime = "09:00:00",
            checkOutTime = "17:00:00",
            totalWorkingHours = "8 hrs 0 mins",
            status = "Present",
            workplaceName = "Headquarters"
        )

        assertEquals("2023-10-25", item.date)
        assertEquals("09:00:00", item.checkInTime)
        assertEquals("17:00:00", item.checkOutTime)
        assertEquals("Present", item.status)
        assertEquals("Headquarters", item.workplaceName)
    }
}
