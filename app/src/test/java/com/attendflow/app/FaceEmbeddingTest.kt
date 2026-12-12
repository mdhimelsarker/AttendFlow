package com.attendflow.app

import com.attendflow.app.utils.FaceEmbeddingUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FaceEmbeddingTest {

    @Test
    fun identicalVectors_returnCosineSimilarityOne() {
        val vectorA = listOf(0.5, 0.4, 0.6, 0.3, 0.3, 1.2, 1.5, 0.4)
        val vectorB = listOf(0.5, 0.4, 0.6, 0.3, 0.3, 1.2, 1.5, 0.4)

        val similarity = FaceEmbeddingUtils.calculateCosineSimilarity(vectorA, vectorB)
        assertEquals(1.0, similarity, 0.0001)
        assertTrue(FaceEmbeddingUtils.isMatch(vectorA, vectorB))
    }

    @Test
    fun differentVectors_belowThreshold_returnMatchFalse() {
        val vectorA = listOf(0.5, 0.4, 0.6, 0.3, 0.3, 1.2, 1.5, 0.4)
        val vectorB = listOf(0.1, 0.9, 0.1, 0.8, 0.2, 0.5, 0.6, 0.1)

        val similarity = FaceEmbeddingUtils.calculateCosineSimilarity(vectorA, vectorB)
        assertTrue(similarity < 0.85)
        assertFalse(FaceEmbeddingUtils.isMatch(vectorA, vectorB))
    }
}
