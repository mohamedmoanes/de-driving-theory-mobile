package com.drivingtheory.repository

import com.drivingtheory.model.AnswerState
import com.drivingtheory.model.QuestionProgress

class InMemoryProgressRepository : ProgressRepository {
    private val progress = mutableMapOf<String, QuestionProgress>()

    override suspend fun getProgress(questionId: String): QuestionProgress? = progress[questionId]

    override suspend fun getAllProgress(): List<QuestionProgress> = progress.values.toList()

    override suspend fun recordAnswer(questionId: String, correct: Boolean) {
        val current = progress[questionId]
        progress[questionId] = QuestionProgress(
            questionId = questionId,
            everCorrect = (current?.everCorrect ?: false) || correct,
            lastAnswerState = if (correct) AnswerState.Correct else AnswerState.Incorrect,
            correctCount = (current?.correctCount ?: 0) + if (correct) 1 else 0,
            incorrectCount = (current?.incorrectCount ?: 0) + if (correct) 0 else 1,
        )
    }
}
