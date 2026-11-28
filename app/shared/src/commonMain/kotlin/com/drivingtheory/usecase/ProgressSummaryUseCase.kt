package com.drivingtheory.usecase

import com.drivingtheory.model.ProgressZone
import com.drivingtheory.model.ProgressZones
import com.drivingtheory.repository.ProgressRepository
import com.drivingtheory.repository.QuestionsRepository

data class ProgressSummary(
    val total: Int,
    val answered: Int,
    val unseen: Int,
    val neverCorrect: Int,
    val needsRetry: Int,
    val mastered: Int,
)

class ProgressSummaryUseCase(
    private val questionsRepository: QuestionsRepository,
    private val progressRepository: ProgressRepository,
) {
    suspend operator fun invoke(licenseClass: String): ProgressSummary {
        val questions = questionsRepository.getQuestionsByClass(licenseClass)
        val progressById = progressRepository.getAllProgress().associateBy { it.questionId }
        var unseen = 0
        var neverCorrect = 0
        var needsRetry = 0
        var mastered = 0

        questions.forEach { question ->
            val progress = progressById[question.id]
            if (ProgressZones.matches(ProgressZone.Unseen, progress)) unseen++
            if (ProgressZones.matches(ProgressZone.NeverCorrect, progress)) neverCorrect++
            if (ProgressZones.matches(ProgressZone.NeedsRetry, progress)) needsRetry++
            if (ProgressZones.matches(ProgressZone.Mastered, progress)) mastered++
        }

        return ProgressSummary(
            total = questions.size,
            answered = questions.count { progressById.containsKey(it.id) },
            unseen = unseen,
            neverCorrect = neverCorrect,
            needsRetry = needsRetry,
            mastered = mastered,
        )
    }
}
