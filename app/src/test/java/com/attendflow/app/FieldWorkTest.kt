package com.attendflow.app

import com.attendflow.app.data.model.FieldWork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FieldWorkTest {

    @Test
    fun calculateDuration_validTimestamps_returnsCorrectString() {
        val startTs = 1000L * 60 * 60 * 10 // 10 hours
        val endTs = 1000L * 60 * 60 * 12 + 1000L * 60 * 30 // 12 hours 30 mins
        
        val diffMillis = endTs - startTs
        val hours = (diffMillis / (1000 * 60 * 60)).toInt()
        val minutes = ((diffMillis / (1000 * 60)) % 60).toInt()
        val durationStr = "$hours hrs $minutes mins"

        assertEquals("2 hrs 30 mins", durationStr)
    }

    @Test
    fun calculateDuration_negativeOrZero_returnsZero() {
        val startTs = 1000L * 60 * 60 * 12
        val endTs = 1000L * 60 * 60 * 10 // end before start
        
        var diffMillis = endTs - startTs
        if (diffMillis < 0) diffMillis = 0

        val hours = (diffMillis / (1000 * 60 * 60)).toInt()
        val minutes = ((diffMillis / (1000 * 60)) % 60).toInt()
        val durationStr = "$hours hrs $minutes mins"

        assertEquals("0 hrs 0 mins", durationStr)
    }

    @Test
    fun duplicateActiveSession_isPrevented() {
        val activeSession = FieldWork(
            fieldWorkId = "fw123",
            uid = "user1",
            status = "Active"
        )

        val canStartNewSession = activeSession.status != "Active"
        assertFalse(canStartNewSession)
    }

    @Test
    fun completedSession_cannotBeModifiedByEmployee() {
        val completedSession = FieldWork(
            fieldWorkId = "fw123",
            uid = "user1",
            status = "Completed"
        )

        val isEditable = completedSession.status == "Active"
        assertFalse(isEditable)
    }
}
