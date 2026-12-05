package com.attendflow.app.data.repository

import android.net.Uri
import com.attendflow.app.data.model.User
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await

class UserRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    suspend fun getUserProfile(uid: String): Result<User> {
        return try {
            val doc = firestore.collection("users").document(uid).get().await()
            val user = doc.toObject(User::class.java)
            if (user != null) {
                Result.success(user)
            } else {
                val authUser = auth.currentUser
                val fallbackUser = User(
                    uid = uid,
                    email = authUser?.email ?: "",
                    name = authUser?.displayName ?: "User"
                )
                Result.success(fallbackUser)
            }
        } catch (e: Exception) {
            val authUser = auth.currentUser
            if (authUser != null) {
                val fallbackUser = User(
                    uid = uid,
                    email = authUser.email ?: "",
                    name = authUser.displayName ?: "User"
                )
                Result.success(fallbackUser)
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun updateUserProfile(
        uid: String,
        name: String,
        phone: String,
        email: String,
        department: String,
        profileImageUrl: String?
    ): Result<Unit> {
        return try {
            val updates = mutableMapOf<String, Any>(
                "name" to name,
                "phone" to phone,
                "email" to email,
                "department" to department
            )
            if (profileImageUrl != null) {
                updates["profileImageUrl"] = profileImageUrl
            }

            firestore.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadProfileImage(uid: String, imageUri: Uri): Result<String> {
        return try {
            val storageRef = storage.reference.child("profile_images/$uid.jpg")
            storageRef.putFile(imageUri).await()
            val downloadUrl = storageRef.downloadUrl.await().toString()
            Result.success(downloadUrl)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        return try {
            val user = auth.currentUser
            if (user != null && user.email != null) {
                val credential = EmailAuthProvider.getCredential(user.email!!, currentPassword)
                user.reauthenticate(credential).await()
                user.updatePassword(newPassword).await()
                Result.success(Unit)
            } else {
                Result.failure(Exception("User not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
