package com.attendflow.app.ui.dashboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendflow.app.data.model.Attendance
import com.attendflow.app.data.model.User
import com.attendflow.app.data.repository.AttendanceRepository
import com.attendflow.app.data.repository.AuthRepository
import com.attendflow.app.data.repository.UserRepository
import com.attendflow.app.utils.Resource
import kotlinx.coroutines.launch

class DashboardViewModel : ViewModel() {

    private val authRepository = AuthRepository()
    private val userRepository = UserRepository()
    private val attendanceRepository = AttendanceRepository()

    private val _userState = MutableLiveData<Resource<User>>()
    val userState: LiveData<Resource<User>> = _userState

    private val _attendanceState = MutableLiveData<Resource<Attendance?>>()
    val attendanceState: LiveData<Resource<Attendance?>> = _attendanceState

    val currentUser get() = authRepository.currentUser

    fun loadDashboardData() {
        val user = currentUser
        if (user == null) {
            _userState.value = Resource.Error("User not logged in")
            return
        }

        _userState.value = Resource.Loading()
        _attendanceState.value = Resource.Loading()

        viewModelScope.launch {
            val userResult = userRepository.getUserProfile(user.uid)
            if (userResult.isSuccess) {
                val userProfile = userResult.getOrNull()!!
                if (!userProfile.isActive) {
                    authRepository.logout()
                    _userState.value = Resource.Error("Account has been deactivated. Please contact administrator.")
                } else {
                    _userState.value = Resource.Success(userProfile)
                }
            } else {
                _userState.value = Resource.Error(userResult.exceptionOrNull()?.message ?: "Failed to load profile")
            }

            val attendanceResult = attendanceRepository.getTodayAttendance(user.uid)
            if (attendanceResult.isSuccess) {
                _attendanceState.value = Resource.Success(attendanceResult.getOrNull())
            } else {
                _attendanceState.value = Resource.Error(attendanceResult.exceptionOrNull()?.message ?: "Failed to load attendance")
            }
        }
    }

    fun logout() {
        authRepository.logout()
    }
}
