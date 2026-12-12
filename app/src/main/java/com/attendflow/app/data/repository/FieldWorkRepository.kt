package com.attendflow.app.data.repository

import com.attendflow.app.data.model.FieldWork
import com.attendflow.app.data.model.FieldWorkAssignment
import com.attendflow.app.data.model.RoutePoint
import com.attendflow.app.data.model.UserLocation
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FieldWorkRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val fieldWorkCollection = firestore.collection("field_work")
    private val assignmentsCollection = firestore.collection("field_work_assignments")
    private val userLocationsCollection = firestore.collection("user_locations")

    suspend fun getActiveFieldWork(uid: String): Result<FieldWork?> {
        return try {
            val querySnapshot = fieldWorkCollection
                .whereEqualTo("uid", uid)
                .whereEqualTo("status", "Active")
                .get()
                .await()

            if (!querySnapshot.isEmpty) {
                val doc = querySnapshot.documents[0]
                val fieldWork = doc.toObject(FieldWork::class.java)
                Result.success(fieldWork)
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun startFieldWork(
        uid: String,
        employeeName: String,
        taskTitle: String,
        taskDescription: String,
        assignmentId: String,
        initialLat: Double,
        initialLng: Double
    ): Result<FieldWork> {
        return try {
            // Check for duplicate active field work
            val activeResult = getActiveFieldWork(uid)
            if (activeResult.isSuccess && activeResult.getOrNull() != null) {
                return Result.failure(Exception("You already have an active field work session. Please end it first."))
            }

            val fieldWorkId = fieldWorkCollection.document().id
            val currentTimestamp = System.currentTimeMillis()
            val startTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(currentTimestamp))
            val route = listOf(RoutePoint(initialLat, initialLng, timestamp = currentTimestamp))

            val fieldWork = FieldWork(
                fieldWorkId = fieldWorkId,
                uid = uid,
                employeeName = employeeName,
                assignmentId = assignmentId,
                taskTitle = taskTitle.ifBlank { "Field Duty" },
                taskDescription = taskDescription,
                startTime = startTime,
                endTime = "",
                startTimestamp = currentTimestamp,
                endTimestamp = 0L,
                startLat = initialLat,
                startLng = initialLng,
                endLat = 0.0,
                endLng = 0.0,
                duration = "0 hrs 0 mins",
                status = "Active",
                routeCoordinates = route
            )

            fieldWorkCollection.document(fieldWorkId).set(fieldWork).await()

            // Update assignment status if assignmentId is present
            if (assignmentId.isNotBlank()) {
                assignmentsCollection.document(assignmentId).update("status", "Active").await()
            }

            // Update live user location document for real-time tracking
            val userLoc = UserLocation(
                uid = uid,
                employeeName = employeeName,
                latitude = initialLat,
                longitude = initialLng,
                timestamp = currentTimestamp,
                trackingStatus = "Tracking Active",
                activeFieldWorkId = fieldWorkId
            )
            userLocationsCollection.document(uid).set(userLoc).await()

            Result.success(fieldWork)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateLiveLocation(userLocation: UserLocation): Result<Unit> {
        return try {
            userLocationsCollection.document(userLocation.uid).set(userLocation).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun appendRoutePoint(fieldWorkId: String, routePoint: RoutePoint): Result<Unit> {
        return try {
            fieldWorkCollection.document(fieldWorkId)
                .update("routeCoordinates", FieldValue.arrayUnion(routePoint))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun endFieldWork(
        fieldWorkId: String,
        finalRoute: List<RoutePoint>,
        finalLat: Double,
        finalLng: Double,
        uid: String = ""
    ): Result<FieldWork> {
        return try {
            val docRef = fieldWorkCollection.document(fieldWorkId)
            val snapshot = docRef.get().await()
            val existing = snapshot.toObject(FieldWork::class.java)
                ?: return Result.failure(Exception("Field work session not found"))

            if (existing.status.equals("Completed", ignoreCase = true)) {
                return Result.failure(Exception("Field work session is already completed"))
            }

            val currentTimestamp = System.currentTimeMillis()
            val endTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(currentTimestamp))

            val startTs = if (existing.startTimestamp > 0) existing.startTimestamp else currentTimestamp
            var diffMillis = currentTimestamp - startTs
            if (diffMillis < 0) diffMillis = 0

            val hours = (diffMillis / (1000 * 60 * 60)).toInt()
            val minutes = ((diffMillis / (1000 * 60)) % 60).toInt()
            val durationStr = "$hours hrs $minutes mins"

            val updates = mapOf<String, Any>(
                "endTime" to endTime,
                "endTimestamp" to currentTimestamp,
                "endLat" to finalLat,
                "endLng" to finalLng,
                "duration" to durationStr,
                "status" to "Completed",
                "routeCoordinates" to finalRoute
            )
            docRef.update(updates).await()

            // Update assignment status if linked
            if (existing.assignmentId.isNotBlank()) {
                assignmentsCollection.document(existing.assignmentId).update("status", "Completed").await()
            }

            if (uid.isNotBlank() || existing.uid.isNotBlank()) {
                val targetUid = uid.ifBlank { existing.uid }
                val updatesLoc = mapOf<String, Any>(
                    "trackingStatus" to "Tracking Inactive",
                    "activeFieldWorkId" to ""
                )
                userLocationsCollection.document(targetUid).update(updatesLoc).await()
            }

            val updatedSnapshot = docRef.get().await()
            val updated = updatedSnapshot.toObject(FieldWork::class.java)!!
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun assignFieldWork(assignment: FieldWorkAssignment): Result<Unit> {
        return try {
            val assignmentId = assignmentsCollection.document().id
            val newAssignment = assignment.copy(
                assignmentId = assignmentId,
                createdAt = System.currentTimeMillis(),
                status = "Pending"
            )
            assignmentsCollection.document(assignmentId).set(newAssignment).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAssignedWork(uid: String): Result<List<FieldWorkAssignment>> {
        return try {
            val querySnapshot = assignmentsCollection
                .whereEqualTo("assignedToUid", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()

            val list = querySnapshot.toObjects(FieldWorkAssignment::class.java)
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAllAssignments(): Result<List<FieldWorkAssignment>> {
        return try {
            val querySnapshot = assignmentsCollection
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()

            val list = querySnapshot.toObjects(FieldWorkAssignment::class.java)
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getFieldWorkHistory(uid: String): Result<List<FieldWork>> {
        return try {
            val querySnapshot = fieldWorkCollection
                .whereEqualTo("uid", uid)
                .orderBy("startTime", Query.Direction.DESCENDING)
                .get()
                .await()

            val list = querySnapshot.toObjects(FieldWork::class.java)
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAllFieldWorkHistory(): Result<List<FieldWork>> {
        return try {
            val querySnapshot = fieldWorkCollection
                .orderBy("startTime", Query.Direction.DESCENDING)
                .get()
                .await()

            val list = querySnapshot.toObjects(FieldWork::class.java)
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAllActiveFieldWorkers(): Result<List<UserLocation>> {
        return try {
            val querySnapshot = userLocationsCollection
                .whereEqualTo("trackingStatus", "Tracking Active")
                .get()
                .await()

            val list = querySnapshot.toObjects(UserLocation::class.java)
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
