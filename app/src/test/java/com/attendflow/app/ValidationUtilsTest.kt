package com.attendflow.app

import com.attendflow.app.utils.ValidationUtils
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationUtilsTest {

    @Test
    fun validEmail_returnsTrue() {
        assertTrue(ValidationUtils.isValidEmail("test@example.com"))
        assertTrue(ValidationUtils.isValidEmail("user.name@domain.co"))
    }

    @Test
    fun invalidEmail_returnsFalse() {
        assertFalse(ValidationUtils.isValidEmail(""))
        assertFalse(ValidationUtils.isValidEmail("invalidemail"))
        assertFalse(ValidationUtils.isValidEmail("test@.com"))
    }

    @Test
    fun validPassword_returnsTrue() {
        assertTrue(ValidationUtils.isValidPassword("123456"))
        assertTrue(ValidationUtils.isValidPassword("securePass123"))
    }

    @Test
    fun invalidPassword_returnsFalse() {
        assertFalse(ValidationUtils.isValidPassword("12345"))
        assertFalse(ValidationUtils.isValidPassword(""))
    }

    @Test
    fun validPhone_returnsTrue() {
        assertTrue(ValidationUtils.isValidPhone("1234567890"))
        assertTrue(ValidationUtils.isValidPhone("+12345678901"))
    }

    @Test
    fun invalidPhone_returnsFalse() {
        assertFalse(ValidationUtils.isValidPhone("12345"))
        assertFalse(ValidationUtils.isValidPhone(""))
    }

    @Test
    fun validEmployeeId_returnsTrue() {
        assertTrue(ValidationUtils.isValidEmployeeId("EMP-001"))
    }

    @Test
    fun invalidEmployeeId_returnsFalse() {
        assertFalse(ValidationUtils.isValidEmployeeId(""))
    }
}
