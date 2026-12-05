package com.attendflow.app.utils

import android.util.Patterns

object ValidationUtils {

    fun isValidEmail(email: String): Boolean {
        return email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    fun isValidPassword(password: String): Boolean {
        // Minimum 6 characters
        return password.length >= 6
    }

    fun isValidPhone(phone: String): Boolean {
        return phone.isNotBlank() && phone.length >= 10
    }

    fun isValidEmployeeId(employeeId: String): Boolean {
        return employeeId.isNotBlank()
    }

    fun isValidName(name: String): Boolean {
        return name.isNotBlank()
    }

    fun isValidDepartment(department: String): Boolean {
        return department.isNotBlank()
    }
}
