package com.attendflow.app.data.repository

import com.attendflow.app.data.model.Leave
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LeaveRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val leaveCollection = firestore.collection("leaves")

    suspend fun applyLeave(
        uid: String,
        employeeName: String,
        leaveType: String,
        startDate: String,
        endDate: String,
        reason: String
    ): Result<Leave> {
        return try {
            val leaveId = leaveCollection.document().id
            val appliedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            val leave = Leave(
                leaveId = leaveId,
                uid = uid,
                employeeName = employeeName,
                leaveType = leaveType,
                startDate = startDate,
                endDate = endDate,
                reason = reason,
                status = "Pending",
                appliedAt = appliedAt
            )

            leaveCollection.document(leaveId).set(leave).await()
            Result.success(leave)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getLeaveHistory(uid: String): Result<List<Leave>> {
        return try {
            val querySnapshot = leaveCollection
                .whereEqualTo("uid", uid)
                .orderBy("appliedAt", Query.Direction.DESCENDING)
                .get()
                .await()

            val list = querySnapshot.toObjects(Leave::class.java)
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
