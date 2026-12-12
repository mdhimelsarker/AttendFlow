package com.attendflow.app.ui.auth

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.attendflow.app.data.model.FaceVerificationLog
import com.attendflow.app.data.model.User
import com.attendflow.app.data.repository.AuthRepository
import com.attendflow.app.databinding.ActivityFaceVerificationBinding
import com.attendflow.app.utils.FaceEmbeddingUtils
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@androidx.camera.core.ExperimentalGetImage
class FaceVerificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFaceVerificationBinding
    private lateinit var cameraExecutor: ExecutorService
    private var imageCapture: ImageCapture? = null

    private val authRepository = AuthRepository()
    private val firestore = FirebaseFirestore.getInstance()

    private var mode: String = ""
    private var isBlinkDetected = false
    private var blinkStep = 0 // 0: eyes open, 1: eyes closed, 2: eyes open again (blink complete)
    private var isProcessing = false

    private var latestDetectedFeatureVector: List<Double> = emptyList()

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val MODE_REGISTER = "mode_register"
        const val MODE_VERIFY = "mode_verify"
        private const val TAG = "FaceVerification"
        private const val SIMILARITY_THRESHOLD = 0.80
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCamera()
        } else {
            Toast.makeText(this, "Camera permission is required for face verification", Toast.LENGTH_LONG).show()
            setResult(RESULT_CANCELED)
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFaceVerificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mode = intent.getStringExtra(EXTRA_MODE) ?: ""
        if (mode != MODE_REGISTER && mode != MODE_VERIFY) {
            Toast.makeText(this, "Invalid or missing face verification mode", Toast.LENGTH_LONG).show()
            setResult(RESULT_CANCELED)
            finish()
            return
        }

        cameraExecutor = Executors.newSingleThreadExecutor()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        binding.viewFinder.implementationMode = androidx.camera.view.PreviewView.ImplementationMode.COMPATIBLE
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
            }

            imageCapture = ImageCapture.Builder().build()

            val highAccuracyOpts = FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .build()

            val detector = FaceDetection.getClient(highAccuracyOpts)

            val imageAnalysis = androidx.camera.core.ImageAnalysis.Builder()
                .setBackpressureStrategy(androidx.camera.core.ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                if (isProcessing) {
                    imageProxy.close()
                    return@setAnalyzer
                }

                val mediaImage = imageProxy.image
                if (mediaImage != null) {
                    val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                    detector.process(image)
                        .addOnSuccessListener { faces ->
                            if (faces.isEmpty()) {
                                runOnUiThread { binding.tvInstruction.text = "No face detected. Please position inside oval." }
                            } else if (faces.size > 1) {
                                runOnUiThread { binding.tvInstruction.text = "Multiple faces detected! Only one person allowed." }
                            } else {
                                val face = faces[0]
                                val vector = FaceEmbeddingUtils.extractLandmarkFeatureVector(face)
                                if (FaceEmbeddingUtils.isValidFeatureVector(vector)) {
                                    latestDetectedFeatureVector = vector
                                }

                                val leftOpen = face.leftEyeOpenProbability
                                val rightOpen = face.rightEyeOpenProbability

                                if (leftOpen != null && rightOpen != null) {
                                    handleLivenessBlink(leftOpen, rightOpen)
                                } else {
                                    runOnUiThread { binding.tvInstruction.text = "Please look straight at the camera." }
                                }
                            }
                        }
                        .addOnFailureListener {
                            // ignore frame failure
                        }
                        .addOnCompleteListener {
                            imageProxy.close()
                        }
                } else {
                    imageProxy.close()
                }
            }

            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageAnalysis, imageCapture
                )
            } catch (exc: Exception) {
                Toast.makeText(this, "Use case binding failed: ${exc.message}", Toast.LENGTH_SHORT).show()
            }

        }, ContextCompat.getMainExecutor(this))
    }

    private fun handleLivenessBlink(leftOpen: Float, rightOpen: Float) {
        val avgOpen = (leftOpen + rightOpen) / 2f

        when (blinkStep) {
            0 -> {
                if (avgOpen > 0.7f) {
                    blinkStep = 1
                    runOnUiThread { binding.tvInstruction.text = "Great! Now please blink your eyes." }
                } else {
                    runOnUiThread { binding.tvInstruction.text = "Please open your eyes wide." }
                }
            }
            1 -> {
                if (avgOpen < 0.2f) {
                    blinkStep = 2
                    runOnUiThread { binding.tvInstruction.text = "Eyes closed. Now open your eyes." }
                }
            }
            2 -> {
                if (avgOpen > 0.7f && !isBlinkDetected) {
                    isBlinkDetected = true
                    isProcessing = true
                    runOnUiThread {
                        binding.tvInstruction.text = "Liveness verification successful!"
                        binding.progressBar.visibility = View.VISIBLE
                    }
                    processFaceData()
                }
            }
        }
    }

    private fun processFaceData() {
        val currentUser = authRepository.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
            setResult(RESULT_CANCELED)
            finish()
            return
        }

        if (!FaceEmbeddingUtils.isValidFeatureVector(latestDetectedFeatureVector)) {
            isProcessing = false
            binding.progressBar.visibility = View.GONE
            Toast.makeText(this, "Invalid face feature vector. Please try again.", Toast.LENGTH_LONG).show()
            isBlinkDetected = false
            blinkStep = 0
            return
        }

        if (mode == MODE_REGISTER) {
            registerFaceFeatureVector(currentUser.uid, latestDetectedFeatureVector)
        } else if (mode == MODE_VERIFY) {
            verifyFaceFeatureVector(currentUser.uid, latestDetectedFeatureVector)
        } else {
            isProcessing = false
            binding.progressBar.visibility = View.GONE
            Toast.makeText(this, "Invalid operation mode", Toast.LENGTH_LONG).show()
            setResult(RESULT_CANCELED)
            finish()
        }
    }

    private fun registerFaceFeatureVector(uid: String, vector: List<Double>) {
        val updates = mapOf(
            "uid" to uid,
            "isFaceRegistered" to true,
            "faceFeatureVector" to vector,
            "isFaceApproved" to true,
            "faceRegisteredAt" to System.currentTimeMillis()
        )

        firestore.collection("users").document(uid)
            .set(updates, SetOptions.merge())
            .addOnSuccessListener {
                // Read back confirmation to guarantee persistence
                firestore.collection("users").document(uid).get()
                    .addOnSuccessListener { doc ->
                        val rawVector = doc.get("faceFeatureVector")
                        val hasValidVec = if (rawVector is List<*>) {
                            FaceEmbeddingUtils.isValidFeatureVector(rawVector.filterIsInstance<Double>())
                        } else {
                            false
                        }
                        if (doc.exists() && (doc.getBoolean("isFaceRegistered") == true || hasValidVec)) {
                            Log.i(TAG, "Face registered successfully and confirmed in Firestore for uid: $uid")
                            logVerificationAttempt(uid, "mode_register", "SUCCESS", 1.0, "Face registered successfully")
                            Toast.makeText(this, "Face registration successful!", Toast.LENGTH_SHORT).show()
                            setResult(RESULT_OK)
                            finish()
                        } else {
                            Log.e(TAG, "Face registration read-back verification failed for uid: $uid")
                            logVerificationAttempt(uid, "mode_register", "FAILURE", 0.0, "Face registration read-back failed")
                            isProcessing = false
                            binding.progressBar.visibility = View.GONE
                            Toast.makeText(this, "Face registration confirmation failed.", Toast.LENGTH_LONG).show()
                            setResult(RESULT_CANCELED)
                            finish()
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Failed to confirm face registration read-back for uid: $uid - ${e.message}", e)
                        logVerificationAttempt(uid, "mode_register", "FAILURE", 0.0, "Face registration read-back exception: ${e.message}")
                        isProcessing = false
                        binding.progressBar.visibility = View.GONE
                        Toast.makeText(this, "Failed to confirm face registration: ${e.message}", Toast.LENGTH_LONG).show()
                        setResult(RESULT_CANCELED)
                        finish()
                    }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Face registration failed for uid: $uid - ${e.message}", e)
                logVerificationAttempt(uid, "mode_register", "FAILURE", 0.0, "Face registration failed: ${e.message}")
                isProcessing = false
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Face registration failed: ${e.message}", Toast.LENGTH_LONG).show()
                setResult(RESULT_CANCELED)
                finish()
            }
    }

    private fun verifyFaceFeatureVector(uid: String, currentVector: List<Double>) {
        firestore.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    Log.w(TAG, "User document does not exist for uid: $uid")
                    logVerificationAttempt(uid, "mode_verify", "FAILED_NO_DOCUMENT", 0.0, "User document does not exist")
                    showVerificationErrorDialog("Face not registered. Please register your face first.")
                    return@addOnSuccessListener
                }

                val user = doc.toObject(User::class.java)
                if (user == null || !user.hasValidFaceRegistration()) {
                    Log.w(TAG, "Face not registered or invalid for uid: $uid")
                    logVerificationAttempt(uid, "mode_verify", "FAILED_NOT_REGISTERED", 0.0, "Face not registered")
                    showVerificationErrorDialog("Face not registered. Please register your face first.")
                    return@addOnSuccessListener
                }

                val enrolledVector = user.faceFeatureVector
                if (!FaceEmbeddingUtils.isValidFeatureVector(enrolledVector)) {
                    Log.w(TAG, "Enrolled feature vector is invalid or empty for uid: $uid")
                    logVerificationAttempt(uid, "mode_verify", "FAILED_INVALID_VECTOR", 0.0, "Enrolled feature vector is invalid or empty")
                    showVerificationErrorDialog("Unable to retrieve registered face data. Please re-register your face.")
                    return@addOnSuccessListener
                }

                val similarity = FaceEmbeddingUtils.calculateCosineSimilarity(currentVector, enrolledVector)
                Log.i(TAG, "Face verification similarity score: $similarity for uid: $uid")

                if (similarity >= SIMILARITY_THRESHOLD) {
                    logVerificationAttempt(uid, "mode_verify", "SUCCESS", similarity, "Face verified successfully")
                    Toast.makeText(this, "Face verification successful!", Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK)
                    finish()
                } else {
                    logVerificationAttempt(uid, "mode_verify", "FAILED_MISMATCH", similarity, "Face mismatch detected")
                    AlertDialog.Builder(this)
                        .setTitle("Face Verification Failed")
                        .setMessage("Face mismatch detected (Similarity: ${(similarity * 100).toInt()}%). Please try again.")
                        .setPositiveButton("OK") { dialog, _ ->
                            dialog.dismiss()
                            setResult(RESULT_CANCELED)
                            finish()
                        }
                        .setCancelable(false)
                        .show()
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to retrieve registered face data from Firestore for uid: $uid - ${e.message}", e)
                logVerificationAttempt(uid, "mode_verify", "FAILED_FIRESTORE_ERROR", 0.0, "Firestore retrieval failed: ${e.message}")
                showVerificationErrorDialog("Unable to retrieve registered face data. Please check your connection and try again.")
            }
    }

    private fun showVerificationErrorDialog(message: String) {
        isProcessing = false
        binding.progressBar.visibility = View.GONE
        AlertDialog.Builder(this)
            .setTitle("Verification Error")
            .setMessage(message)
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
                setResult(RESULT_CANCELED)
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun logVerificationAttempt(uid: String, logMode: String, outcome: String, similarity: Double, details: String) {
        val logRef = firestore.collection("face_verification_logs").document()
        val log = FaceVerificationLog(
            logId = logRef.id,
            uid = uid,
            timestamp = System.currentTimeMillis(),
            mode = logMode,
            outcome = outcome,
            similarityScore = similarity,
            details = details
        )
        logRef.set(log)
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}
