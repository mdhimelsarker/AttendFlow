package com.attendflow.app.data.model

data class FaceVerificationLog(
    val logId: String = "",
    val uid: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val mode: String = "", // MODE_REGISTER or MODE_VERIFY
    val outcome: String = "", // SUCCESS, FAILED_MISMATCH, FAILED_NO_FACE, FAILED_LIVENESS
    val similarityScore: Double = 0.0,
    val details: String = ""
)
