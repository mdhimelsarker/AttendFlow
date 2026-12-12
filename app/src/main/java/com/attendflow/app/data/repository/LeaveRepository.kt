package com.attendflow.app.data.repository

import android.content.Context
import android.net.Uri
import com.attendflow.app.data.model.Leave
import com.attendflow.app.data.model.LeaveBalance
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LeaveRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val leaveCollection = firestore.collection("leaves")
    private val balancesCollection = firestore.collection("leave_balances")
    private val storage = FirebaseStorage.getInstance("gs://attendflow-himel.firebasestorage.app")
    private val storageRef = storage.reference

    suspend fun getLeaveBalance(uid: String): Result<LeaveBalance> {
        return try {
            val doc = balancesCollection.document(uid).get().await()
            if (doc.exists()) {
                val balance = doc.toObject(LeaveBalance::class.java) ?: LeaveBalance(uid = uid)
                Result.success(balance)
            } else {
                val defaultBalance = LeaveBalance(uid = uid)
                balancesCollection.document(uid).set(defaultBalance).await()
                Result.success(defaultBalance)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkOverlap(uid: String, startDate: String, endDate: String): Result<Boolean> {
        return try {
            val querySnapshot = leaveCollection
                .whereEqualTo("uid", uid)
                .whereIn("status", listOf("Pending", "Approved"))
                .get()
                .await()

            val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val newStart = format.parse(startDate)?.time ?: 0L
            val newEnd = format.parse(endDate)?.time ?: 0L

            for (doc in querySnapshot.documents) {
                val leave = doc.toObject(Leave::class.java) ?: continue
                val existingStart = format.parse(leave.startDate)?.time ?: 0L
                val existingEnd = format.parse(leave.endDate)?.time ?: 0L

                if (maxOf(newStart, existingStart) <= minOf(newEnd, existingEnd)) {
                    return Result.success(true)
                }
            }
            Result.success(false)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun applyLeave(
        uid: String,
        employeeName: String,
        leaveType: String,
        startDate: String,
        endDate: String,
        reason: String,
        documentUri: Uri?,
        context: Context? = null
    ): Result<Leave> {
        return try {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val startDt = format.parse(startDate)
            val endDt = format.parse(endDate)

            if (startDt == null || endDt == null || startDt.after(endDt)) {
                return Result.failure(Exception("Invalid date range: Start date must not be after end date."))
            }

            val isOverlapping = checkOverlap(uid, startDate, endDate).getOrElse { false }
            if (isOverlapping) {
                return Result.failure(Exception("Leave request overlaps with an existing pending or approved leave."))
            }

            val diffMillis = endDt.time - startDt.time
            val durationDays = ((diffMillis / (1000 * 60 * 60 * 24)).toInt()) + 1

            val leaveId = leaveCollection.document().id
            val currentTimestamp = System.currentTimeMillis()
            val appliedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(currentTimestamp))

            var documentRefStr = ""
            var documentUrlStr = ""

            if (documentUri != null && context != null) {
                try {
                    val contentResolver = context.contentResolver
                    val mimeType = contentResolver.getType(documentUri) ?: "application/octet-stream"
                    val extension = when {
                        mimeType.contains("pdf", ignoreCase = true) -> "pdf"
                        mimeType.contains("image/png", ignoreCase = true) -> "png"
                        mimeType.contains("image", ignoreCase = true) -> "jpg"
                        else -> "pdf"
                    }

                    val fileRef = storageRef.child("leave_attachments/$uid/$leaveId.$extension")
                    val metadata = com.google.firebase.storage.StorageMetadata.Builder()
                        .setContentType(mimeType)
                        .build()

                    val uploadTask = fileRef.putFile(documentUri, metadata).await()
                    if (uploadTask.task.isSuccessful) {
                        documentRefStr = fileRef.path
                        try {
                            documentUrlStr = fileRef.downloadUrl.await().toString()
                        } catch (e: Exception) {
                            val se = e as? StorageException
                            throw Exception("Failed to retrieve document download URL: ${e.message} (Code: ${se?.errorCode})")
                        }
                    } else {
                        throw Exception("Firebase Storage upload failed.")
                    }
                } catch (e: Exception) {
                    return Result.failure(e)
                }
            }

            val leave = Leave(
                leaveId = leaveId,
                uid = uid,
                employeeName = employeeName,
                leaveType = leaveType,
                startDate = startDate,
                endDate = endDate,
                durationDays = durationDays,
                reason = reason,
                supportingDocumentRef = documentRefStr,
                supportingDocumentUrl = documentUrlStr,
                status = "Pending",
                appliedAt = appliedAt,
                appliedTimestamp = currentTimestamp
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
                .orderBy("appliedTimestamp", Query.Direction.DESCENDING)
                .get()
                .await()

            val list = querySnapshot.toObjects(Leave::class.java)
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAllLeaves(): Result<List<Leave>> {
        return try {
            val querySnapshot = leaveCollection
                .orderBy("appliedTimestamp", Query.Direction.DESCENDING)
                .get()
                .await()

            val list = querySnapshot.toObjects(Leave::class.java)
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun approveLeave(leaveId: String, approverId: String, approverName: String, comments: String): Result<Unit> {
        return try {
            firestore.runTransaction { transaction ->
                val leaveRef = leaveCollection.document(leaveId)
                val leaveSnapshot = transaction.get(leaveRef)
                val leave = leaveSnapshot.toObject(Leave::class.java)
                    ?: throw Exception("Leave request not found")

                if (leave.status != "Pending") {
                    throw Exception("Leave request is already ${leave.status}")
                }

                val balanceRef = balancesCollection.document(leave.uid)
                val balanceSnapshot = transaction.get(balanceRef)
                var balance = balanceSnapshot.toObject(LeaveBalance::class.java) ?: LeaveBalance(uid = leave.uid)

                when (leave.leaveType.lowercase()) {
                    "sick" -> {
                        val newUsed = balance.sickUsed + leave.durationDays
                        if (newUsed > balance.sickTotal) {
                            throw Exception("Insufficient sick leave balance (${balance.sickTotal - balance.sickUsed} days remaining)")
                        }
                        balance = balance.copy(sickUsed = newUsed)
                    }
                    "casual" -> {
                        val newUsed = balance.casualUsed + leave.durationDays
                        if (newUsed > balance.casualTotal) {
                            throw Exception("Insufficient casual leave balance (${balance.casualTotal - balance.casualUsed} days remaining)")
                        }
                        balance = balance.copy(casualUsed = newUsed)
                    }
                    "annual" -> {
                        val newUsed = balance.annualUsed + leave.durationDays
                        if (newUsed > balance.annualTotal) {
                            throw Exception("Insufficient annual leave balance (${balance.annualTotal - balance.annualUsed} days remaining)")
                        }
                        balance = balance.copy(annualUsed = newUsed)
                    }
                }

                transaction.set(balanceRef, balance)

                val updates = mapOf<String, Any>(
                    "status" to "Approved",
                    "approverId" to approverId,
                    "approverName" to approverName,
                    "decisionComments" to comments,
                    "decisionTimestamp" to System.currentTimeMillis()
                )
                transaction.update(leaveRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rejectLeave(leaveId: String, approverId: String, approverName: String, comments: String): Result<Unit> {
        return try {
            val updates = mapOf<String, Any>(
                "status" to "Rejected",
                "approverId" to approverId,
                "approverName" to approverName,
                "decisionComments" to comments,
                "decisionTimestamp" to System.currentTimeMillis()
            )
            leaveCollection.document(leaveId).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelLeave(leaveId: String, uid: String): Result<Unit> {
        return try {
            firestore.runTransaction { transaction ->
                val leaveRef = leaveCollection.document(leaveId)
                val leaveSnapshot = transaction.get(leaveRef)
                val leave = leaveSnapshot.toObject(Leave::class.java)
                    ?: throw Exception("Leave request not found")

                if (leave.uid != uid) {
                    throw Exception("Unauthorized to cancel this leave")
                }

                if (leave.status == "Approved") {
                    val balanceRef = balancesCollection.document(uid)
                    val balanceSnapshot = transaction.get(balanceRef)
                    var balance = balanceSnapshot.toObject(LeaveBalance::class.java) ?: LeaveBalance(uid = uid)

                    when (leave.leaveType.lowercase()) {
                        "sick" -> balance = balance.copy(sickUsed = maxOf(0, balance.sickUsed - leave.durationDays))
                        "casual" -> balance = balance.copy(casualUsed = maxOf(0, balance.casualUsed - leave.durationDays))
                        "annual" -> balance = balance.copy(annualUsed = maxOf(0, balance.annualUsed - leave.durationDays))
                    }
                    transaction.set(balanceRef, balance)
                } else if (leave.status != "Pending") {
                    throw Exception("Cannot cancel a ${leave.status} leave")
                }

                transaction.update(leaveRef, "status", "Cancelled")
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
