package com.attendflow.app.data.repository

import com.attendflow.app.data.model.Attendance
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AttendanceRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val attendanceCollection = firestore.collection("attendance")

    suspend fun getTodayAttendance(uid: String): Result<Attendance?> {
        return try {
            val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val querySnapshot = attendanceCollection
                .whereEqualTo("uid", uid)
                .whereEqualTo("date", currentDate)
                .get()
                .await()

            if (!querySnapshot.isEmpty) {
                val doc = querySnapshot.documents[0]
                val attendance = doc.toObject(Attendance::class.java)
                Result.success(attendance)
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkIn(uid: String, lat: Double, lng: Double): Result<Attendance> {
        return try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val calendar = Calendar.getInstance()
            val currentDate = dateFormat.format(calendar.time)
            val currentTime = timeFormat.format(calendar.time)

            // Check if already checked in today
            val existing = getTodayAttendance(uid).getOrNull()
            if (existing != null && existing.checkInTime.isNotBlank()) {
                return Result.failure(Exception("Already checked in today"))
            }

            // Determine if Late (after 09:30:00 AM)
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            val minute = calendar.get(Calendar.MINUTE)
            val status = if (hour > 9 || (hour == 9 && minute > 30)) "Late" else "Present"

            val attendanceId = attendanceCollection.document().id
            val attendance = Attendance(
                attendanceId = attendanceId,
                uid = uid,
                date = currentDate,
                checkInTime = currentTime,
                checkOutTime = "",
                totalWorkingHours = "",
                status = status,
                checkInLat = lat,
                checkInLng = lng
            )

            attendanceCollection.document(attendanceId).set(attendance).await()
            Result.success(attendance)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkOut(uid: String, lat: Double, lng: Double): Result<Attendance> {
        return try {
            val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val currentTime = timeFormat.format(Date())

            val existingResult = getTodayAttendance(uid)
            val existing = existingResult.getOrNull()

            if (existing == null || existing.checkInTime.isBlank()) {
                return Result.failure(Exception("You have not checked in today"))
            }
            if (existing.checkOutTime.isNotBlank()) {
                return Result.failure(Exception("Already checked out today"))
            }

            // Calculate working hours
            val format = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val checkInDate = format.parse(existing.checkInTime)
            val checkOutDate = format.parse(currentTime)

            var workingHoursStr = "0 hrs 0 mins"
            if (checkInDate != null && checkOutDate != null) {
                var diffMillis = checkOutDate.time - checkInDate.time
                if (diffMillis < 0) diffMillis = 0
                val hours = diffMillis / (1000 * 60 * 60)
                val minutes = (diffMillis / (1000 * 60)) % 60
                workingHoursStr = "$hours hrs $minutes mins"
            }

            val updatedAttendance = existing.copy(
                checkOutTime = currentTime,
                totalWorkingHours = workingHoursStr,
                checkOutLat = lat,
                checkOutLng = lng
            )

            attendanceCollection.document(existing.attendanceId).set(updatedAttendance).await()
            Result.success(updatedAttendance)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAttendanceHistory(uid: String): Result<List<Attendance>> {
        return try {
            val querySnapshot = attendanceCollection
                .whereEqualTo("uid", uid)
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .await()

            val list = querySnapshot.toObjects(Attendance::class.java)
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
