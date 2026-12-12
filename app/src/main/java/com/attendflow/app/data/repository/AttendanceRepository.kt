package com.attendflow.app.data.repository

import com.attendflow.app.data.model.Attendance
import com.attendflow.app.data.model.AttendanceCorrection
import com.attendflow.app.data.model.ShiftConfig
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
    private val correctionsCollection = firestore.collection("attendance_corrections")

    suspend fun fetchShiftConfig(): ShiftConfig {
        return try {
            val doc = firestore.collection("settings").document("shift_config").get().await()
            val config = doc.toObject(ShiftConfig::class.java)
            config ?: ShiftConfig()
        } catch (e: Exception) {
            ShiftConfig()
        }
    }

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

    suspend fun checkIn(
        uid: String,
        lat: Double,
        lng: Double,
        accuracy: Float = 0.0f,
        workplaceId: String = "",
        workplaceName: String = "",
        faceVerified: Boolean = true,
        faceRef: String = ""
    ): Result<Attendance> {
        return try {
            val shiftConfig = fetchShiftConfig()
            val calendar = Calendar.getInstance()
            val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)
            val currentTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(calendar.time)
            val currentTimestamp = System.currentTimeMillis()

            // Check existing check-in to prevent duplicate
            val existing = getTodayAttendance(uid).getOrNull()
            if (existing != null && existing.checkInTime.isNotBlank()) {
                return Result.failure(Exception("Already checked in today"))
            }

            // Calculate Late status based on shiftConfig (startTime + gracePeriodMinutes)
            val shiftStartParts = shiftConfig.startTime.split(":")
            val shiftStartHour = shiftStartParts.getOrNull(0)?.toIntOrNull() ?: 9
            val shiftStartMin = shiftStartParts.getOrNull(1)?.toIntOrNull() ?: 0

            val shiftCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, shiftStartHour)
                set(Calendar.MINUTE, shiftStartMin + shiftConfig.gracePeriodMinutes)
                set(Calendar.SECOND, 0)
            }

            val isLate = calendar.after(shiftCal)
            val status = if (isLate) "Late" else "Present"

            val attendanceId = attendanceCollection.document().id
            val attendance = Attendance(
                attendanceId = attendanceId,
                uid = uid,
                date = currentDate,
                checkInTime = currentTime,
                checkOutTime = "",
                checkInTimestamp = currentTimestamp,
                checkOutTimestamp = 0L,
                totalWorkingHours = "",
                overtimeHours = "0 hrs 0 mins",
                status = status,
                isLate = isLate,
                isEarlyDeparture = false,
                checkInLat = lat,
                checkInLng = lng,
                checkInAccuracy = accuracy,
                workplaceId = workplaceId,
                workplaceName = workplaceName,
                faceVerified = faceVerified,
                faceVerificationRef = faceRef
            )

            attendanceCollection.document(attendanceId).set(attendance).await()
            Result.success(attendance)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkOut(
        uid: String,
        lat: Double,
        lng: Double,
        accuracy: Float = 0.0f
    ): Result<Attendance> {
        return try {
            val shiftConfig = fetchShiftConfig()
            val calendar = Calendar.getInstance()
            val currentTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(calendar.time)
            val currentTimestamp = System.currentTimeMillis()

            val existingResult = getTodayAttendance(uid)
            val existing = existingResult.getOrNull()

            if (existing == null || existing.checkInTime.isBlank()) {
                return Result.failure(Exception("You have not checked in today"))
            }
            if (existing.checkOutTime.isNotBlank()) {
                return Result.failure(Exception("Already checked out today"))
            }

            // Calculate working hours
            val checkInTimestamp = if (existing.checkInTimestamp > 0) existing.checkInTimestamp else {
                val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                format.parse("${existing.date} ${existing.checkInTime}")?.time ?: currentTimestamp
            }

            var diffMillis = currentTimestamp - checkInTimestamp
            if (diffMillis < 0) diffMillis = 0

            val diffHoursDouble = diffMillis.toDouble() / (1000 * 60 * 60)
            val hours = (diffMillis / (1000 * 60 * 60)).toInt()
            val minutes = ((diffMillis / (1000 * 60)) % 60).toInt()
            val workingHoursStr = "$hours hrs $minutes mins"

            // Check early departure based on shift end time
            val shiftEndParts = shiftConfig.endTime.split(":")
            val shiftEndHour = shiftEndParts.getOrNull(0)?.toIntOrNull() ?: 17
            val shiftEndMin = shiftEndParts.getOrNull(1)?.toIntOrNull() ?: 0

            val shiftEndCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, shiftEndHour)
                set(Calendar.MINUTE, shiftEndMin)
                set(Calendar.SECOND, 0)
            }
            val isEarlyDeparture = calendar.before(shiftEndCal)

            // Overtime calculation
            var overtimeStr = "0 hrs 0 mins"
            if (diffHoursDouble > shiftConfig.standardWorkingHours) {
                val otMillis = ((diffHoursDouble - shiftConfig.standardWorkingHours) * 3600 * 1000).toLong()
                val otHours = (otMillis / (1000 * 60 * 60)).toInt()
                val otMins = ((otMillis / (1000 * 60)) % 60).toInt()
                overtimeStr = "$otHours hrs $otMins mins"
            }

            // Status determination (Half-Day if duration < halfDayThresholdHours)
            val finalStatus = if (diffHoursDouble < shiftConfig.halfDayThresholdHours) {
                "Half-Day"
            } else {
                existing.status // Keep Late or Present
            }

            val updatedAttendance = existing.copy(
                checkOutTime = currentTime,
                checkOutTimestamp = currentTimestamp,
                totalWorkingHours = workingHoursStr,
                overtimeHours = overtimeStr,
                status = finalStatus,
                isEarlyDeparture = isEarlyDeparture,
                checkOutLat = lat,
                checkOutLng = lng,
                checkOutAccuracy = accuracy
            )

            attendanceCollection.document(existing.attendanceId).set(updatedAttendance).await()
            Result.success(updatedAttendance)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitCorrectionRequest(request: AttendanceCorrection): Result<Unit> {
        return try {
            val docRef = correctionsCollection.document()
            val reqWithId = request.copy(requestId = docRef.id)
            docRef.set(reqWithId).await()
            Result.success(Unit)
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
