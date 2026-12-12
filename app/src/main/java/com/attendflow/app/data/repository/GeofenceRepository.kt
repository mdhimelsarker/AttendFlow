package com.attendflow.app.data.repository

import com.attendflow.app.data.model.GeofenceEvent
import com.attendflow.app.data.model.OfficeLocation
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class GeofenceRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val workplacesCollection = firestore.collection("workplaces")
    private val eventsCollection = firestore.collection("geofence_events")

    suspend fun getWorkplaces(): Result<List<OfficeLocation>> {
        return try {
            val snapshot = workplacesCollection.get().await()
            val list = snapshot.toObjects(OfficeLocation::class.java).filter { it.isActive || it.active }
            if (list.isEmpty()) {
                val mainOffice = fetchMainOfficeFallback()
                Result.success(listOf(mainOffice))
            } else {
                Result.success(list)
            }
        } catch (e: Exception) {
            val fallback = fetchMainOfficeFallback()
            Result.success(listOf(fallback))
        }
    }

    private suspend fun fetchMainOfficeFallback(): OfficeLocation {
        return try {
            val doc = firestore.collection("settings").document("office_location").get().await()
            val office = doc.toObject(OfficeLocation::class.java)
            office ?: OfficeLocation()
        } catch (e: Exception) {
            OfficeLocation()
        }
    }

    suspend fun getAssignedWorkplaces(uid: String): Result<List<OfficeLocation>> {
        val allWorkplacesResult = getWorkplaces()
        if (allWorkplacesResult.isFailure) return allWorkplacesResult

        val all = allWorkplacesResult.getOrDefault(listOf())
        val assigned = all.filter { office ->
            office.assignedEmployeeIds.isEmpty() || office.assignedEmployeeIds.contains(uid)
        }

        return Result.success(if (assigned.isNotEmpty()) assigned else all)
    }

    suspend fun saveWorkplace(workplace: OfficeLocation): Result<OfficeLocation> {
        return try {
            val docRef = if (workplace.workplaceId.isNotBlank() && workplace.workplaceId != "BRAC_UNIVERSITY_MAIN") {
                workplacesCollection.document(workplace.workplaceId)
            } else {
                workplacesCollection.document("BRAC_UNIVERSITY_MAIN")
            }

            val savedWorkplace = workplace.copy(
                workplaceId = docRef.id,
                geofenceId = "GEOFENCE_${docRef.id}",
                isActive = true,
                active = true,
                updatedAt = System.currentTimeMillis()
            )

            docRef.set(savedWorkplace).await()
            Result.success(savedWorkplace)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logGeofenceEvent(event: GeofenceEvent): Result<Unit> {
        return try {
            val docRef = eventsCollection.document()
            val eventWithId = event.copy(eventId = docRef.id)
            docRef.set(eventWithId).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
