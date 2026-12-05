package com.attendflow.app.ui.profile

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendflow.app.data.model.User
import com.attendflow.app.data.repository.AuthRepository
import com.attendflow.app.data.repository.UserRepository
import com.attendflow.app.utils.Resource
import kotlinx.coroutines.launch

class ProfileViewModel : ViewModel() {

    private val authRepository = AuthRepository()
    private val userRepository = UserRepository()

    private val _userState = MutableLiveData<Resource<User>>()
    val userState: LiveData<Resource<User>> = _userState

    private val _updateState = MutableLiveData<Resource<String>>()
    val updateState: LiveData<Resource<String>> = _updateState

    private val _passwordState = MutableLiveData<Resource<String>>()
    val passwordState: LiveData<Resource<String>> = _passwordState

    val currentUser = authRepository.currentUser

    fun loadProfile() {
        val user = currentUser ?: return
        _userState.value = Resource.Loading()
        viewModelScope.launch {
            val result = userRepository.getUserProfile(user.uid)
            if (result.isSuccess) {
                _userState.value = Resource.Success(result.getOrNull()!!)
            } else {
                _userState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to load profile")
            }
        }
    }

    fun updateProfile(name: String, phone: String, email: String, department: String, imageUri: Uri?) {
        val user = currentUser ?: return
        if (name.isBlank()) {
            _updateState.value = Resource.Error("Name cannot be empty")
            return
        }

        _updateState.value = Resource.Loading()
        viewModelScope.launch {
            var imageUrl: String? = null
            if (imageUri != null) {
                val uploadResult = userRepository.uploadProfileImage(user.uid, imageUri)
                if (uploadResult.isSuccess) {
                    imageUrl = uploadResult.getOrNull()
                } else {
                    _updateState.value = Resource.Error("Failed to upload profile image")
                    return@launch
                }
            }

            val result = userRepository.updateUserProfile(user.uid, name, phone, email, department, imageUrl)
            if (result.isSuccess) {
                _updateState.value = Resource.Success("Profile updated successfully!")
                loadProfile()
            } else {
                _updateState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Update failed")
            }
        }
    }

    fun changePassword(currentPass: String, newPass: String) {
        if (currentPass.isBlank() || newPass.length < 6) {
            _passwordState.value = Resource.Error("Enter valid passwords (new password must be at least 6 chars)")
            return
        }

        _passwordState.value = Resource.Loading()
        viewModelScope.launch {
            val result = userRepository.changePassword(currentPass, newPass)
            if (result.isSuccess) {
                _passwordState.value = Resource.Success("Password changed successfully!")
            } else {
                _passwordState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Password change failed")
            }
        }
    }
}
