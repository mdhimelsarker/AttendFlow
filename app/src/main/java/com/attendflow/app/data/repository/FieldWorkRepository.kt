package com.attendflow.app.data.repository

import com.attendflow.app.data.model.FieldWork
import com.attendflow.app.data.model.RoutePoint
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FieldWorkRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val fieldWorkCollection = firestore.collection("field_work")

    suspend fun startFieldWork(uid: String, taskDescription: String, initialLat: Double, initialLng: Double): Result<FieldWork> {
        return try {
            val fieldWorkId = fieldWorkCollection.document().id
            val startTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            val route = listOf(RoutePoint(initialLat, initialLng))

            val fieldWork = FieldWork(
                fieldWorkId = fieldWorkId,
                uid = uid,
                taskDescription = taskDescription,
                startTime = startTime,
                endTime = "",
                duration = "0 hrs 0 mins",
                status = "Active",
                routeCoordinates = route
            )

            fieldWorkCollection.document(fieldWorkId).set(fieldWork).await()
            Result.success(fieldWork)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateRoute(fieldWorkId: String, newRoute: List<RoutePoint>): Result<Unit> {
        return try {
            fieldWorkCollection.document(fieldWorkId).update("routeCoordinates", newRoute).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun endFieldWork(fieldWorkId: String, finalRoute: List<RoutePoint>, duration: String): Result<FieldWork> {
        return try {
            val endTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            val docRef = fieldWorkCollection.document(fieldWorkId)
            
            val updates = mapOf(
                "endTime" to endTime,
                "duration" to duration,
                "status" to "Completed",
                "routeCoordinates" to finalRoute
            )
            docRef.update(updates).await()

            val snapshot = docRef.get().await()
            val updated = snapshot.toObject(FieldWork::class.java)!!
            Result.success(updated)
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
}
