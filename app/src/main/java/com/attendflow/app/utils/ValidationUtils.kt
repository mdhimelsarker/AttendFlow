package com.attendflow.app.utils

object ValidationUtils {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}$")

    fun isValidEmail(email: String): Boolean {
        return email.isNotBlank() && EMAIL_REGEX.matches(email)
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
