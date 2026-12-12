package com.attendflow.app.utils

import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceLandmark
import kotlin.math.sqrt

object FaceEmbeddingUtils {

    /**
     * Extracts a normalized 8-dimensional geometric facial landmark feature vector from ML Kit Face.
     */
    fun extractLandmarkFeatureVector(face: Face): List<Double> {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position
        val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position
        val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position

        if (leftEye == null || rightEye == null || nose == null || mouthLeft == null || mouthRight == null) {
            return emptyList()
        }

        // Inter-pupillary distance (eye distance)
        val eyeDist = distance(leftEye.x, leftEye.y, rightEye.x, rightEye.y).toDouble()
        if (eyeDist <= 0.0) return emptyList()

        // Normalize all relative distances by eye distance
        val leftEyeToNose = distance(leftEye.x, leftEye.y, nose.x, nose.y) / eyeDist
        val rightEyeToNose = distance(rightEye.x, rightEye.y, nose.x, nose.y) / eyeDist
        val mouthWidth = distance(mouthLeft.x, mouthLeft.y, mouthRight.x, mouthRight.y) / eyeDist
        val noseToMouthLeft = distance(nose.x, nose.y, mouthLeft.x, mouthLeft.y) / eyeDist
        val noseToMouthRight = distance(nose.x, nose.y, mouthRight.x, mouthRight.y) / eyeDist

        val bounds = face.boundingBox
        val faceWidthToEyeDist = bounds.width().toDouble() / eyeDist
        val faceHeightToEyeDist = bounds.height().toDouble() / eyeDist
        val noseYRatio = (nose.y - bounds.top).toDouble() / bounds.height().toDouble()

        val vector = listOf(
            leftEyeToNose,
            rightEyeToNose,
            mouthWidth,
            noseToMouthLeft,
            noseToMouthRight,
            faceWidthToEyeDist,
            faceHeightToEyeDist,
            noseYRatio
        )

        return if (isValidFeatureVector(vector)) vector else emptyList()
    }

    /**
     * Validates that the feature vector has exactly 8 values and contains no NaN or infinite numbers.
     */
    fun isValidFeatureVector(vector: List<Double>?): Boolean {
        if (vector == null || vector.size != 8) return false
        return vector.all { it.isFinite() && !it.isNaN() }
    }

    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        return sqrt(dx * dx + dy * dy)
    }

    /**
     * Calculates Cosine Similarity between two feature vectors (0.0 to 1.0).
     */
    fun calculateCosineSimilarity(v1: List<Double>, v2: List<Double>): Double {
        if (!isValidFeatureVector(v1) || !isValidFeatureVector(v2)) return 0.0

        var dotProduct = 0.0
        var normA = 0.0
        var normB = 0.0

        for (i in v1.indices) {
            dotProduct += v1[i] * v2[i]
            normA += v1[i] * v1[i]
            normB += v2[i] * v2[i]
        }

        if (normA == 0.0 || normB == 0.0) return 0.0
        val similarity = dotProduct / (sqrt(normA) * sqrt(normB))
        return if (similarity.isFinite() && !similarity.isNaN()) similarity.coerceIn(0.0, 1.0) else 0.0
    }

    /**
     * Determines whether two feature vectors match based on similarity threshold (>= 0.80).
     */
    fun isMatch(v1: List<Double>, v2: List<Double>, similarityThreshold: Double = 0.80): Boolean {
        if (!isValidFeatureVector(v1) || !isValidFeatureVector(v2)) return false
        val similarity = calculateCosineSimilarity(v1, v2)
        return similarity >= similarityThreshold
    }
}
