package com.drivingtheory.repository

import com.drivingtheory.model.AnswerState
import com.drivingtheory.model.QuestionProgress

class InMemoryProgressRepository(
    private val store: ProgressStore = InMemoryProgressStore(),
) : ProgressRepository {
    private val progress = store.load().toMutableMap()

    override suspend fun getProgress(questionId: String): QuestionProgress? = progress[questionId]

    override suspend fun getAllProgress(): List<QuestionProgress> = progress.values.toList()

    override suspend fun recordAnswer(questionId: String, correct: Boolean) {
        val current = progress[questionId]
        val updated = QuestionProgress(
            questionId = questionId,
            everCorrect = (current?.everCorrect ?: false) || correct,
            lastAnswerState = if (correct) AnswerState.Correct else AnswerState.Incorrect,
            correctCount = (current?.correctCount ?: 0) + if (correct) 1 else 0,
            incorrectCount = (current?.incorrectCount ?: 0) + if (correct) 0 else 1,
        )
        progress[questionId] = updated
        store.save(questionId, updated)
    }
}
