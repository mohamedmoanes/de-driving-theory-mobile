package com.drivingtheory.repository

import com.drivingtheory.model.QuestionProgress

interface ProgressStore {
    fun load(): Map<String, QuestionProgress>
    fun save(questionId: String, progress: QuestionProgress)
}
