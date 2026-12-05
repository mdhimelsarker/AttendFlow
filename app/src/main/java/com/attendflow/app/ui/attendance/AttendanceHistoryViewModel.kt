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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AttendanceHistoryViewModel : ViewModel() {

    private val authRepository = AuthRepository()
    private val attendanceRepository = AttendanceRepository()

    private val _attendanceListState = MutableLiveData<Resource<List<Attendance>>>()
    val attendanceListState: LiveData<Resource<List<Attendance>>> = _attendanceListState

    private var fullList: List<Attendance> = listOf()

    fun loadAttendanceHistory() {
        val user = authRepository.currentUser ?: return
        _attendanceListState.value = Resource.Loading()
        viewModelScope.launch {
            val result = attendanceRepository.getAttendanceHistory(user.uid)
            if (result.isSuccess) {
                fullList = result.getOrNull() ?: listOf()
                _attendanceListState.value = Resource.Success(fullList)
            } else {
                _attendanceListState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to load history")
            }
        }
    }

    fun filterHistory(filterType: String) {
        if (fullList.isEmpty()) return

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val calendar = Calendar.getInstance()

        when (filterType) {
            "All" -> {
                _attendanceListState.value = Resource.Success(fullList)
            }
            "Week" -> {
                // Current week records
                val currentYear = calendar.get(Calendar.YEAR)
                val currentWeek = calendar.get(Calendar.WEEK_OF_YEAR)
                val filtered = fullList.filter { item ->
                    try {
                        val date = dateFormat.parse(item.date)
                        if (date != null) {
                            calendar.time = date
                            calendar.get(Calendar.YEAR) == currentYear && calendar.get(Calendar.WEEK_OF_YEAR) == currentWeek
                        } else false
                    } catch (e: Exception) {
                        false
                    }
                }
                _attendanceListState.value = Resource.Success(filtered)
            }
            "Month" -> {
                // Current month records
                val currentYear = calendar.get(Calendar.YEAR)
                val currentMonth = calendar.get(Calendar.MONTH)
                val filtered = fullList.filter { item ->
                    try {
                        val date = dateFormat.parse(item.date)
                        if (date != null) {
                            calendar.time = date
                            calendar.get(Calendar.YEAR) == currentYear && calendar.get(Calendar.MONTH) == currentMonth
                        } else false
                    } catch (e: Exception) {
                        false
                    }
                }
                _attendanceListState.value = Resource.Success(filtered)
            }
        }
    }
}
