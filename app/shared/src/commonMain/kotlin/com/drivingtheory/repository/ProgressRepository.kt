package com.drivingtheory.repository

import com.drivingtheory.model.QuestionProgress

interface ProgressRepository {
    suspend fun getProgress(questionId: String): QuestionProgress?
    suspend fun getAllProgress(): List<QuestionProgress>
    suspend fun recordAnswer(questionId: String, correct: Boolean)
}
