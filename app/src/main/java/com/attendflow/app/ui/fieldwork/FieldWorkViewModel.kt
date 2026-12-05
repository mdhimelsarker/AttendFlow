package com.attendflow.app.ui.fieldwork

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendflow.app.data.model.FieldWork
import com.attendflow.app.data.model.RoutePoint
import com.attendflow.app.data.repository.AuthRepository
import com.attendflow.app.data.repository.FieldWorkRepository
import com.attendflow.app.utils.Resource
import kotlinx.coroutines.launch

class FieldWorkViewModel : ViewModel() {

    private val authRepository = AuthRepository()
    private val fieldWorkRepository = FieldWorkRepository()

    private val _historyState = MutableLiveData<Resource<List<FieldWork>>>()
    val historyState: LiveData<Resource<List<FieldWork>>> = _historyState

    private val _actionState = MutableLiveData<Resource<FieldWork>>()
    val actionState: LiveData<Resource<FieldWork>> = _actionState

    val currentUser = authRepository.currentUser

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

    fun startFieldWork(taskDescription: String, lat: Double, lng: Double) {
        val user = currentUser ?: return
        if (taskDescription.isBlank()) {
            _actionState.value = Resource.Error("Please enter task description")
            return
        }

        _actionState.value = Resource.Loading()
        viewModelScope.launch {
            val result = fieldWorkRepository.startFieldWork(user.uid, taskDescription, lat, lng)
            if (result.isSuccess) {
                _actionState.value = Resource.Success(result.getOrNull()!!)
                loadHistory()
            } else {
                _actionState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to start field work")
            }
        }
    }

    fun updateRoute(fieldWorkId: String, route: List<RoutePoint>) {
        viewModelScope.launch {
            fieldWorkRepository.updateRoute(fieldWorkId, route)
        }
    }

    fun endFieldWork(fieldWorkId: String, finalRoute: List<RoutePoint>, duration: String) {
        _actionState.value = Resource.Loading()
        viewModelScope.launch {
            val result = fieldWorkRepository.endFieldWork(fieldWorkId, finalRoute, duration)
            if (result.isSuccess) {
                _actionState.value = Resource.Success(result.getOrNull()!!)
                loadHistory()
            } else {
                _actionState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to end field work")
            }
        }
    }
}
