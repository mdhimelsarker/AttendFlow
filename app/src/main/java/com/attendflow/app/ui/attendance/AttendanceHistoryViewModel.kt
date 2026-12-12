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
import java.util.TimeZone

class AttendanceHistoryViewModel : ViewModel() {

    private val authRepository = AuthRepository()
    private val attendanceRepository = AttendanceRepository()

    private val _attendanceListState = MutableLiveData<Resource<List<Attendance>>>()
    val attendanceListState: LiveData<Resource<List<Attendance>>> = _attendanceListState

    private val _summaryState = MutableLiveData<AttendanceSummary>()
    val summaryState: LiveData<AttendanceSummary> = _summaryState

    private var fullList: List<Attendance> = listOf()
    val currentUser get() = authRepository.currentUser

    data class AttendanceSummary(
        val totalPresent: Int = 0,
        val totalLate: Int = 0,
        val totalHalfDay: Int = 0,
        val totalAbsent: Int = 0,
        val summaryText: String = "Present: 0 | Late: 0 | Half-Day: 0"
    )

    fun loadAttendanceHistory(targetUid: String? = null) {
        val user = currentUser ?: return
        _attendanceListState.value = Resource.Loading()
        viewModelScope.launch {
            val uidToFetch = targetUid ?: user.uid
            val result = attendanceRepository.getAttendanceHistory(uidToFetch)
            if (result.isSuccess) {
                fullList = result.getOrNull() ?: listOf()
                _attendanceListState.value = Resource.Success(fullList)
                calculateSummary(fullList)
            } else {
                _attendanceListState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to load history")
            }
        }
    }

    private fun calculateSummary(list: List<Attendance>) {
        val present = list.count { it.status.equals("Present", ignoreCase = true) || it.status.equals("Late", ignoreCase = true) }
        val late = list.count { it.isLate || it.status.equals("Late", ignoreCase = true) }
        val halfDay = list.count { it.status.equals("Half-Day", ignoreCase = true) }
        val absent = list.count { it.status.equals("Absent", ignoreCase = true) }

        val summary = AttendanceSummary(
            totalPresent = present,
            totalLate = late,
            totalHalfDay = halfDay,
            totalAbsent = absent,
            summaryText = "Present: $present | Late: $late | Half-Day: $halfDay"
        )
        _summaryState.value = summary
    }

    fun filterHistory(filterType: String) {
        if (fullList.isEmpty()) {
            _attendanceListState.value = Resource.Success(listOf())
            calculateSummary(listOf())
            return
        }

        val tz = TimeZone.getTimeZone("Asia/Dhaka")
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply {
            timeZone = tz
        }
        val calendar = Calendar.getInstance(tz)

        val filtered = when (filterType) {
            "All" -> fullList
            "Week" -> {
                calendar.firstDayOfWeek = Calendar.MONDAY
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)

                // Roll back to the most recent Monday
                while (calendar.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
                    calendar.add(Calendar.DAY_OF_MONTH, -1)
                }
                val startOfWeekMs = calendar.timeInMillis

                // End of week (next Monday 00:00:00)
                calendar.add(Calendar.DAY_OF_MONTH, 7)
                val endOfWeekMs = calendar.timeInMillis

                fullList.filter { item ->
                    try {
                        val date = dateFormat.parse(item.date)
                        if (date != null) {
                            val itemMs = date.time
                            itemMs in startOfWeekMs until endOfWeekMs
                        } else false
                    } catch (e: Exception) {
                        false
                    }
                }
            }
            "Month" -> {
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                val startOfMonthMs = calendar.timeInMillis

                calendar.add(Calendar.MONTH, 1)
                val startOfNextMonthMs = calendar.timeInMillis

                fullList.filter { item ->
                    try {
                        val date = dateFormat.parse(item.date)
                        if (date != null) {
                            val itemMs = date.time
                            itemMs in startOfMonthMs until startOfNextMonthMs
                        } else false
                    } catch (e: Exception) {
                        false
                    }
                }
            }
            else -> fullList
        }

        _attendanceListState.value = Resource.Success(filtered)
        calculateSummary(filtered)
    }
}
