package com.drivingtheory.repository

import com.drivingtheory.usecase.ExamAttempt

interface ExamAttemptRepository {
    fun save(attempt: ExamAttempt)
    fun get(id: String): ExamAttempt?
}

class InMemoryExamAttemptRepository : ExamAttemptRepository {
    private val attempts = mutableMapOf<String, ExamAttempt>()

    override fun save(attempt: ExamAttempt) {
        attempts[attempt.id] = attempt
    }

    override fun get(id: String): ExamAttempt? = attempts[id]
}
