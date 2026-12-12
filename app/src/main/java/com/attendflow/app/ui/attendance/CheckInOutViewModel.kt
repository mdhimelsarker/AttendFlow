package com.attendflow.app.ui.attendance

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendflow.app.data.model.Attendance
import com.attendflow.app.data.repository.AttendanceRepository
import com.attendflow.app.data.repository.AuthRepository
import com.attendflow.app.utils.Resource
import kotlinx.coroutines.launch

class CheckInOutViewModel : ViewModel() {

    private val authRepository = AuthRepository()
    private val attendanceRepository = AttendanceRepository()

    private val _attendanceState = MutableLiveData<Resource<Attendance?>>()
    val attendanceState: LiveData<Resource<Attendance?>> = _attendanceState

    private val _actionState = MutableLiveData<Resource<String>>()
    val actionState: LiveData<Resource<String>> = _actionState

    val currentUser get() = authRepository.currentUser

    fun loadTodayAttendance() {
        val user = currentUser ?: return
        _attendanceState.value = Resource.Loading()
        viewModelScope.launch {
            val result = attendanceRepository.getTodayAttendance(user.uid)
            if (result.isSuccess) {
                _attendanceState.value = Resource.Success(result.getOrNull())
            } else {
                _attendanceState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to load attendance")
            }
        }
    }

    fun checkIn(
        lat: Double,
        lng: Double,
        accuracy: Float = 0.0f,
        workplaceId: String = "",
        workplaceName: String = "",
        faceRef: String = ""
    ) {
        val user = currentUser ?: return
        _actionState.value = Resource.Loading()
        viewModelScope.launch {
            val result = attendanceRepository.checkIn(
                user.uid,
                lat,
                lng,
                accuracy = accuracy,
                workplaceId = workplaceId,
                workplaceName = workplaceName,
                faceVerified = true,
                faceRef = faceRef
            )
            if (result.isSuccess) {
                val att = result.getOrNull()!!
                val msg = if (att.isLate) "Checked in (Late arrival recorded)" else "Checked in successfully!"
                _actionState.value = Resource.Success(msg)
                loadTodayAttendance()
            } else {
                _actionState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Check-in failed")
            }
        }
    }

    fun checkOut(lat: Double, lng: Double, accuracy: Float = 0.0f) {
        val user = currentUser ?: return
        _actionState.value = Resource.Loading()
        viewModelScope.launch {
            val result = attendanceRepository.checkOut(user.uid, lat, lng, accuracy = accuracy)
            if (result.isSuccess) {
                val att = result.getOrNull()!!
                val msg = "Checked out! Duration: ${att.totalWorkingHours} (Status: ${att.status})"
                _actionState.value = Resource.Success(msg)
                loadTodayAttendance()
            } else {
                _actionState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Check-out failed")
            }
        }
    }
}
