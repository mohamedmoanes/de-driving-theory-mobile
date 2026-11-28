package com.drivingtheory.repository

import com.drivingtheory.model.QuestionProgress

class InMemoryProgressStore : ProgressStore {
    private val progress = mutableMapOf<String, QuestionProgress>()

    override fun load(): Map<String, QuestionProgress> = progress.toMap()

    override fun save(questionId: String, progress: QuestionProgress) {
        this.progress[questionId] = progress
    }
}
