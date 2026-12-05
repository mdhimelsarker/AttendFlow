package com.attendflow.app.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendflow.app.data.repository.AuthRepository
import com.attendflow.app.utils.Resource
import com.attendflow.app.utils.ValidationUtils
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.launch

class ForgotPasswordViewModel : ViewModel() {

    private val authRepository = AuthRepository()

    private val _resetState = MutableLiveData<Resource<Void?>>()
    val resetState: LiveData<Resource<Void?>> = _resetState

    fun sendPasswordReset(email: String) {
        if (!ValidationUtils.isValidEmail(email)) {
            _resetState.value = Resource.Error("Please enter a valid email address")
            return
        }

        _resetState.value = Resource.Loading()
        viewModelScope.launch {
            val result = authRepository.forgotPassword(email)
            if (result.isSuccess) {
                _resetState.value = Resource.Success(null)
            } else {
                val exception = result.exceptionOrNull()
                val errorMsg = when (exception) {
                    is FirebaseAuthInvalidUserException -> "No user account found with this email address."
                    is FirebaseAuthInvalidCredentialsException -> "Invalid email address format."
                    else -> exception?.localizedMessage ?: "Failed to send password reset email."
                }
                _resetState.value = Resource.Error(errorMsg)
            }
        }
    }
}
