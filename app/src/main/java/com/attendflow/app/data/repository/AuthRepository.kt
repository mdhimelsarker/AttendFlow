package com.attendflow.app.data.repository

import com.attendflow.app.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AuthRepository {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()

    val currentUser get() = auth.currentUser

    fun isUserLoggedIn(): Boolean {
        return auth.currentUser != null
    }

    fun isEmailVerified(): Boolean {
        return auth.currentUser?.isEmailVerified ?: false
    }

    suspend fun reloadUser(): Result<Boolean> {
        return try {
            auth.currentUser?.reload()?.await()
            Result.success(auth.currentUser?.isEmailVerified ?: false)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendEmailVerification(): Result<Unit> {
        return try {
            val user = auth.currentUser
            if (user != null) {
                user.sendEmailVerification().await()
                Result.success(Unit)
            } else {
                Result.failure(Exception("No current user to send verification email"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkEmployeeIdExists(employeeId: String): Result<Boolean> {
        return try {
            val querySnapshot = firestore.collection("users")
                .whereEqualTo("employeeId", employeeId.trim())
                .limit(1)
                .get()
                .await()
            Result.success(!querySnapshot.isEmpty)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun login(email: String, password: String): Result<User> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val firebaseUser = authResult.user
            if (firebaseUser != null) {
                val userDocRef = firestore.collection("users").document(firebaseUser.uid)
                val userDoc = userDocRef.get().await()
                val user = userDoc.toObject(User::class.java)
                if (user != null) {
                    if (!user.isActive) {
                        auth.signOut()
                        return Result.failure(Exception("Account is deactivated. Please contact administrator."))
                    }
                    Result.success(user)
                } else {
                    val basicUser = User(
                        uid = firebaseUser.uid,
                        email = firebaseUser.email ?: email.trim(),
                        isActive = true
                    )
                    userDocRef.set(basicUser, SetOptions.merge()).await()
                    Result.success(basicUser)
                }
            } else {
                Result.failure(Exception("Login failed: User is null"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun register(
        employeeId: String,
        fullName: String,
        email: String,
        phone: String,
        department: String,
        password: String
    ): Result<User> {
        return try {
            // Check if employee ID already exists
            val existsResult = checkEmployeeIdExists(employeeId)
            if (existsResult.isSuccess && existsResult.getOrDefault(false)) {
                return Result.failure(Exception("Employee ID '$employeeId' is already registered."))
            }

            val authResult = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val firebaseUser = authResult.user
            if (firebaseUser != null) {
                // Send verification email
                try {
                    firebaseUser.sendEmailVerification().await()
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val user = User(
                    uid = firebaseUser.uid,
                    employeeId = employeeId.trim(),
                    name = fullName.trim(),
                    email = email.trim(),
                    phone = phone.trim(),
                    department = department.trim(),
                    role = "employee", // Security: Always force employee role on registration
                    joiningDate = currentDate,
                    isActive = true
                )

                firestore.collection("users").document(firebaseUser.uid).set(user, SetOptions.merge()).await()
                Result.success(user)
            } else {
                Result.failure(Exception("Registration failed: User is null"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun forgotPassword(email: String): Result<Void?> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success(null)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserProfile(uid: String): Result<User> {
        return try {
            val doc = firestore.collection("users").document(uid).get().await()
            val user = doc.toObject(User::class.java)
            if (user != null) {
                if (!user.isActive) {
                    auth.signOut()
                    return Result.failure(Exception("Account is deactivated."))
                }
                Result.success(user)
            } else {
                Result.failure(Exception("User profile not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        auth.signOut()
    }
}
