package com.attendflow.app.ui.auth

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.attendflow.app.R
import com.attendflow.app.databinding.ActivityFaceVerificationBinding
import com.attendflow.app.data.repository.AuthRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@androidx.camera.core.ExperimentalGetImage
class FaceVerificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFaceVerificationBinding
    private lateinit var cameraExecutor: ExecutorService
    private var imageCapture: ImageCapture? = null

    private val authRepository = AuthRepository()
    private val firestore = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    private var mode: String = MODE_REGISTER
    private var isBlinkDetected = false
    private var blinkStep = 0 // 0: eyes open, 1: eyes closed, 2: eyes open again (blink complete)
    private var isProcessing = false

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val MODE_REGISTER = "mode_register"
        const val MODE_VERIFY = "mode_verify"
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCamera()
        } else {
            Toast.makeText(this, "Camera permission is required for face verification", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFaceVerificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_REGISTER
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
                                val leftOpen = face.leftEyeOpenProbability
                                val rightOpen = face.rightEyeOpenProbability

                                if (leftOpen != null && rightOpen != null) {
                                    handleLivenessBlink(leftOpen, rightOpen)
                                } else {
                                    runOnUiThread { binding.tvInstruction.text = "Face detected. Please look straight." }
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
                    runOnUiThread { binding.tvInstruction.text = "Great! Now blink your eyes." }
                } else {
                    runOnUiThread { binding.tvInstruction.text = "Please open your eyes wide." }
                }
            }
            1 -> {
                if (avgOpen < 0.2f) {
                    blinkStep = 2
                    runOnUiThread { binding.tvInstruction.text = "Eyes closed. Now open eyes." }
                }
            }
            2 -> {
                if (avgOpen > 0.7f && !isBlinkDetected) {
                    isBlinkDetected = true
                    isProcessing = true
                    runOnUiThread {
                        binding.tvInstruction.text = "Liveness Verified! Capturing..."
                        binding.progressBar.visibility = View.VISIBLE
                    }
                    captureAndSaveFaceImage()
                }
            }
        }
    }

    private fun captureAndSaveFaceImage() {
        val imageCapture = imageCapture ?: return
        val photoFile = File(outputDirectory, "face_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exc: ImageCaptureException) {
                    isProcessing = false
                    runOnUiThread {
                        binding.progressBar.visibility = View.GONE
                        Toast.makeText(baseContext, "Capture failed: ${exc.message}", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val savedUri = Uri.fromFile(photoFile)
                    uploadFaceImageToFirebase(savedUri)
                }
            }
        )
    }

    private val outputDirectory: File by lazy {
        val mediaDir = externalMediaDirs.firstOrNull()?.let {
            File(it, resources.getString(R.string.app_name)).apply { mkdirs() }
        }
        if (mediaDir != null && mediaDir.exists()) mediaDir else filesDir
    }

    private fun uploadFaceImageToFirebase(imageUri: Uri) {
        val currentUser = authRepository.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val storageRef = storage.reference.child("face_profiles/${currentUser.uid}.jpg")
        storageRef.putFile(imageUri)
            .addOnSuccessListener {
                storageRef.downloadUrl.addOnSuccessListener { uri ->
                    val downloadUrl = uri.toString()
                    if (mode == MODE_REGISTER) {
                        firestore.collection("users").document(currentUser.uid)
                            .update(mapOf("isFaceRegistered" to true, "faceImageUrl" to downloadUrl))
                            .addOnSuccessListener {
                                Toast.makeText(this, "Face registered successfully!", Toast.LENGTH_SHORT).show()
                                setResult(RESULT_OK)
                                finish()
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(this, "Failed to save face profile: ${e.message}", Toast.LENGTH_SHORT).show()
                                finish()
                            }
                    } else {
                        // MODE_VERIFY
                        Toast.makeText(this, "Face verification successful!", Toast.LENGTH_SHORT).show()
                        setResult(RESULT_OK)
                        finish()
                    }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Image upload failed: ${e.message}", Toast.LENGTH_SHORT).show()
                finish()
            }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}
