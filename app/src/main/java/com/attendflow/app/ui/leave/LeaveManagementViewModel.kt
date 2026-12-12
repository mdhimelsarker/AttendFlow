package com.attendflow.app.ui.leave

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendflow.app.data.model.Leave
import com.attendflow.app.data.model.LeaveBalance
import com.attendflow.app.data.repository.AuthRepository
import com.attendflow.app.data.repository.LeaveRepository
import com.attendflow.app.data.repository.UserRepository
import com.attendflow.app.utils.Resource
import kotlinx.coroutines.launch

class LeaveManagementViewModel : ViewModel() {

    private val authRepository = AuthRepository()
    private val userRepository = UserRepository()
    private val leaveRepository = LeaveRepository()

    private val _leaveListState = MutableLiveData<Resource<List<Leave>>>()
    val leaveListState: LiveData<Resource<List<Leave>>> = _leaveListState

    private val _applyState = MutableLiveData<Resource<String>>()
    val applyState: LiveData<Resource<String>> = _applyState

    private val _balanceState = MutableLiveData<Resource<LeaveBalance>>()
    val balanceState: LiveData<Resource<LeaveBalance>> = _balanceState

    private var fullList: List<Leave> = listOf()
    val currentUser = authRepository.currentUser

    fun loadData() {
        loadLeaveHistory()
        loadLeaveBalance()
    }

    fun loadLeaveBalance() {
        val user = currentUser ?: return
        viewModelScope.launch {
            val result = leaveRepository.getLeaveBalance(user.uid)
            if (result.isSuccess) {
                _balanceState.value = Resource.Success(result.getOrNull() ?: LeaveBalance())
            } else {
                _balanceState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to load balance")
            }
        }
    }

    fun loadLeaveHistory() {
        val user = currentUser ?: return
        _leaveListState.value = Resource.Loading()
        viewModelScope.launch {
            val result = leaveRepository.getLeaveHistory(user.uid)
            if (result.isSuccess) {
                fullList = result.getOrNull() ?: listOf()
                _leaveListState.value = Resource.Success(fullList)
            } else {
                _leaveListState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to load leave history")
            }
        }
    }

    fun applyLeave(leaveType: String, startDate: String, endDate: String, reason: String) {
        val user = currentUser
        if (user == null) {
            _applyState.value = Resource.Error("User not logged in")
            return
        }
        if (leaveType.isBlank() || startDate.isBlank() || endDate.isBlank() || reason.isBlank()) {
            _applyState.value = Resource.Error("Please fill in all required fields")
            return
        }

        _applyState.value = Resource.Loading()
        viewModelScope.launch {
            val userProfileResult = userRepository.getUserProfile(user.uid)
            val employeeName = userProfileResult.getOrNull()?.name ?: "Employee"

            val result = leaveRepository.applyLeave(user.uid, employeeName, leaveType, startDate, endDate, reason, null)
            if (result.isSuccess) {
                _applyState.value = Resource.Success("Leave application submitted successfully!")
                loadLeaveHistory()
                loadLeaveBalance()
            } else {
                _applyState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to submit leave")
            }
        }
    }

    fun cancelLeave(leaveId: String) {
        val user = currentUser ?: return
        _applyState.value = Resource.Loading()
        viewModelScope.launch {
            val result = leaveRepository.cancelLeave(leaveId, user.uid)
            if (result.isSuccess) {
                _applyState.value = Resource.Success("Leave cancelled successfully")
                loadLeaveHistory()
                loadLeaveBalance()
            } else {
                _applyState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to cancel leave")
            }
        }
    }

    fun filterLeaves(statusFilter: String) {
        if (fullList.isEmpty()) {
            _leaveListState.value = Resource.Success(listOf())
            return
        }
        if (statusFilter.equals("All", ignoreCase = true)) {
            _leaveListState.value = Resource.Success(fullList)
        } else {
            val filtered = fullList.filter { it.status.equals(statusFilter, ignoreCase = true) }
            _leaveListState.value = Resource.Success(filtered)
        }
    }
}
