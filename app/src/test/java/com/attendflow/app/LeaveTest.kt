package com.attendflow.app

import com.attendflow.app.data.model.LeaveBalance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class LeaveTest {

    @Test
    fun dateValidation_startDateAfterEndDate_isInvalid() {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val start = format.parse("2023-11-05")!!
        val end = format.parse("2023-11-01")!!

        val isValid = !start.after(end)
        assertFalse(isValid)
    }

    @Test
    fun dateValidation_startDateBeforeOrEqualEndDate_isValid() {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val start = format.parse("2023-11-01")!!
        val end = format.parse("2023-11-05")!!

        val isValid = !start.after(end)
        assertTrue(isValid)
    }

    @Test
    fun leaveBalanceDeduction_calculatesRemainingCorrectly() {
        val balance = LeaveBalance(
            uid = "user1",
            sickTotal = 10,
            sickUsed = 2,
            casualTotal = 12,
            casualUsed = 0,
            annualTotal = 15,
            annualUsed = 5
        )

        val sickRemaining = balance.sickTotal - balance.sickUsed
        val casualRemaining = balance.casualTotal - balance.casualUsed
        val annualRemaining = balance.annualTotal - balance.annualUsed

        assertEquals(8, sickRemaining)
        assertEquals(12, casualRemaining)
        assertEquals(10, annualRemaining)
    }

    @Test
    fun overlapDetection_overlappingDates_returnsTrue() {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val newStart = format.parse("2023-11-03")!!.time
        val newEnd = format.parse("2023-11-07")!!.time

        val existingStart = format.parse("2023-11-01")!!.time
        val existingEnd = format.parse("2023-11-05")!!.time

        val isOverlapping = maxOf(newStart, existingStart) <= minOf(newEnd, existingEnd)
        assertTrue(isOverlapping)
    }

    @Test
    fun overlapDetection_nonOverlappingDates_returnsFalse() {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val newStart = format.parse("2023-11-10")!!.time
        val newEnd = format.parse("2023-11-12")!!.time

        val existingStart = format.parse("2023-11-01")!!.time
        val existingEnd = format.parse("2023-11-05")!!.time

        val isOverlapping = maxOf(newStart, existingStart) <= minOf(newEnd, existingEnd)
        assertFalse(isOverlapping)
    }
}
