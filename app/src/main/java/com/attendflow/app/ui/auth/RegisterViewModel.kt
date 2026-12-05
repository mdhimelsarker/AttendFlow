package com.attendflow.app.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendflow.app.data.model.User
import com.attendflow.app.data.repository.AuthRepository
import com.attendflow.app.utils.Resource
import com.attendflow.app.utils.ValidationUtils
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.launch

class RegisterViewModel : ViewModel() {

    private val authRepository = AuthRepository()

    private val _registerState = MutableLiveData<Resource<User>>()
    val registerState: LiveData<Resource<User>> = _registerState

    fun register(
        employeeId: String,
        fullName: String,
        email: String,
        phone: String,
        department: String,
        password: String,
        confirmPassword: String
    ) {
        if (!ValidationUtils.isValidEmployeeId(employeeId)) {
            _registerState.value = Resource.Error("Please enter Employee ID")
            return
        }
        if (!ValidationUtils.isValidName(fullName)) {
            _registerState.value = Resource.Error("Please enter Full Name")
            return
        }
        if (!ValidationUtils.isValidEmail(email)) {
            _registerState.value = Resource.Error("Please enter a valid email address")
            return
        }
        if (!ValidationUtils.isValidPhone(phone)) {
            _registerState.value = Resource.Error("Please enter a valid phone number (at least 10 digits)")
            return
        }
        if (!ValidationUtils.isValidDepartment(department)) {
            _registerState.value = Resource.Error("Please enter Department")
            return
        }
        if (!ValidationUtils.isValidPassword(password)) {
            _registerState.value = Resource.Error("Password must be at least 6 characters")
            return
        }
        if (password != confirmPassword) {
            _registerState.value = Resource.Error("Passwords do not match")
            return
        }

        _registerState.value = Resource.Loading()
        viewModelScope.launch {
            val result = authRepository.register(employeeId, fullName, email, phone, department, password)
            if (result.isSuccess) {
                _registerState.value = Resource.Success(result.getOrNull()!!)
            } else {
                val exception = result.exceptionOrNull()
                val errorMsg = when (exception) {
                    is FirebaseAuthUserCollisionException -> "This email address is already registered in Firebase. Please login instead."
                    is FirebaseAuthWeakPasswordException -> "Password is too weak. Please use a stronger password."
                    is FirebaseAuthInvalidCredentialsException -> "Invalid email address format."
                    is FirebaseFirestoreException -> {
                        if (exception.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                            "Permission Denied: Please check Cloud Firestore rules in Firebase Console."
                        } else {
                            exception.localizedMessage ?: "Database error"
                        }
                    }
                    else -> exception?.localizedMessage ?: "Registration failed"
                }
                _registerState.value = Resource.Error(errorMsg)
            }
        }
    }
}
