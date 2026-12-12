package com.attendflow.app.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendflow.app.data.model.User
import com.attendflow.app.data.repository.AuthRepository
import com.attendflow.app.utils.Resource
import com.attendflow.app.utils.ValidationUtils
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {

    private val authRepository = AuthRepository()

    private val _loginState = MutableLiveData<Resource<User>>()
    val loginState: LiveData<Resource<User>> = _loginState

    private val _verificationState = MutableLiveData<Resource<String>>()
    val verificationState: LiveData<Resource<String>> = _verificationState

    fun isUserLoggedIn(): Boolean {
        return authRepository.isUserLoggedIn()
    }

    fun isEmailVerified(): Boolean {
        return authRepository.isEmailVerified()
    }

    fun login(email: String, password: String) {
        if (!ValidationUtils.isValidEmail(email)) {
            _loginState.value = Resource.Error("Please enter a valid email address")
            return
        }
        if (!ValidationUtils.isValidPassword(password)) {
            _loginState.value = Resource.Error("Password must be at least 6 characters")
            return
        }

        _loginState.value = Resource.Loading()
        viewModelScope.launch {
            val result = authRepository.login(email, password)
            if (result.isSuccess) {
                _loginState.value = Resource.Success(result.getOrNull()!!)
            } else {
                _loginState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Login failed")
            }
        }
    }

    fun resendVerificationEmail() {
        _verificationState.value = Resource.Loading()
        viewModelScope.launch {
            val result = authRepository.sendEmailVerification()
            if (result.isSuccess) {
                _verificationState.value = Resource.Success("Verification email sent! Please check your inbox.")
            } else {
                _verificationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to send verification email.")
            }
        }
    }
}
