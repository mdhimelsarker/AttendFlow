package com.attendflow.app.data.model

import com.google.firebase.firestore.PropertyName

data class User(
    val uid: String = "",
    val employeeId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val department: String = "",
    val role: String = "employee",
    val joiningDate: String = "",
    val profileImageUrl: String = "",
    @get:PropertyName("isFaceRegistered")
    val isFaceRegistered: Boolean = false,
    val faceImageUrl: String = "",
    val faceFeatureVector: List<Double> = emptyList(),
    val isFaceApproved: Boolean = false,
    val isActive: Boolean = true,
    val assignedWorkplaceIds: List<String> = emptyList()
) {
    fun hasValidFaceRegistration(): Boolean {
        val hasVector = faceFeatureVector.size == 8 && faceFeatureVector.all { it.isFinite() && !it.isNaN() }
        return isFaceRegistered || hasVector
    }
}
