package com.attendflow.app.ui.fieldwork

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendflow.app.data.model.FieldWork
import com.attendflow.app.data.model.FieldWorkAssignment
import com.attendflow.app.data.model.RoutePoint
import com.attendflow.app.data.repository.AuthRepository
import com.attendflow.app.data.repository.FieldWorkRepository
import com.attendflow.app.data.repository.UserRepository
import com.attendflow.app.utils.Resource
import kotlinx.coroutines.launch

class FieldWorkViewModel : ViewModel() {

    private val authRepository = AuthRepository()
    private val fieldWorkRepository = FieldWorkRepository()
    private val userRepository = UserRepository()

    private val _historyState = MutableLiveData<Resource<List<FieldWork>>>()
    val historyState: LiveData<Resource<List<FieldWork>>> = _historyState

    private val _actionState = MutableLiveData<Resource<FieldWork>>()
    val actionState: LiveData<Resource<FieldWork>> = _actionState

    private val _activeSessionState = MutableLiveData<Resource<FieldWork?>>()
    val activeSessionState: LiveData<Resource<FieldWork?>> = _activeSessionState

    private val _assignmentsState = MutableLiveData<Resource<List<FieldWorkAssignment>>>()
    val assignmentsState: LiveData<Resource<List<FieldWorkAssignment>>> = _assignmentsState

    val currentUser get() = authRepository.currentUser

    fun loadData() {
        val user = currentUser ?: return
        loadHistory()
        loadActiveSession()
        loadAssignments()
    }

    fun loadActiveSession() {
        val user = currentUser ?: return
        viewModelScope.launch {
            val result = fieldWorkRepository.getActiveFieldWork(user.uid)
            if (result.isSuccess) {
                _activeSessionState.value = Resource.Success(result.getOrNull())
            } else {
                _activeSessionState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to load active session")
            }
        }
    }

    fun loadHistory() {
        val user = currentUser ?: return
        _historyState.value = Resource.Loading()
        viewModelScope.launch {
            val result = fieldWorkRepository.getFieldWorkHistory(user.uid)
            if (result.isSuccess) {
                _historyState.value = Resource.Success(result.getOrNull() ?: listOf())
            } else {
                _historyState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to load history")
            }
        }
    }

    fun loadAssignments() {
        val user = currentUser ?: return
        viewModelScope.launch {
            val result = fieldWorkRepository.getAssignedWork(user.uid)
            if (result.isSuccess) {
                _assignmentsState.value = Resource.Success(result.getOrNull() ?: listOf())
            } else {
                _assignmentsState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to load assignments")
            }
        }
    }

    fun startFieldWork(taskTitle: String, taskDescription: String, assignmentId: String, lat: Double, lng: Double) {
        val user = currentUser ?: return
        if (taskDescription.isBlank()) {
            _actionState.value = Resource.Error("Please enter task description")
            return
        }

        _actionState.value = Resource.Loading()
        viewModelScope.launch {
            val userProfileResult = userRepository.getUserProfile(user.uid)
            val employeeName = userProfileResult.getOrNull()?.name ?: user.email ?: "Employee"

            val result = fieldWorkRepository.startFieldWork(
                uid = user.uid,
                employeeName = employeeName,
                taskTitle = taskTitle,
                taskDescription = taskDescription,
                assignmentId = assignmentId,
                initialLat = lat,
                initialLng = lng
            )
            if (result.isSuccess) {
                _actionState.value = Resource.Success(result.getOrNull()!!)
                loadHistory()
                loadActiveSession()
            } else {
                _actionState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to start field work")
            }
        }
    }

    fun endFieldWork(fieldWorkId: String, finalRoute: List<RoutePoint>, finalLat: Double, finalLng: Double) {
        val user = currentUser
        _actionState.value = Resource.Loading()
        viewModelScope.launch {
            val result = fieldWorkRepository.endFieldWork(
                fieldWorkId = fieldWorkId,
                finalRoute = finalRoute,
                finalLat = finalLat,
                finalLng = finalLng,
                uid = user?.uid ?: ""
            )
            if (result.isSuccess) {
                _actionState.value = Resource.Success(result.getOrNull()!!)
                loadHistory()
                loadActiveSession()
            } else {
                _actionState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to end field work")
            }
        }
    }
}
