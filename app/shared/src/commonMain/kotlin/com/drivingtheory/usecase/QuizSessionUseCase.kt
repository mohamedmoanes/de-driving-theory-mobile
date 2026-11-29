package com.drivingtheory.usecase

import com.drivingtheory.model.ProgressZone
import com.drivingtheory.model.ProgressZones
import com.drivingtheory.model.Question
import com.drivingtheory.repository.ProgressRepository
import com.drivingtheory.repository.QuestionsRepository

data class QuizScope(
    val licenseClass: String,
    val themeId: String? = null,
    val chapterId: String? = null,
)

class QuizSessionUseCase(
    private val questionsRepository: QuestionsRepository,
    private val progressRepository: ProgressRepository,
) {
    suspend fun questionsFor(scope: QuizScope): List<Question> = when {
        scope.chapterId != null -> questionsRepository.getQuestionsByChapterIdAndClass(
            scope.chapterId,
            scope.licenseClass,
        )
        scope.themeId != null -> questionsRepository.getQuestionsByThemeAndClass(
            scope.themeId,
            scope.licenseClass,
        )
        else -> questionsRepository.getQuestionsByClass(scope.licenseClass)
    }

    suspend fun nextQuestion(scope: QuizScope): Question? {
        val questions = questionsFor(scope)
        val progressById = progressRepository.getAllProgress().associateBy { it.questionId }
        return questions.firstOrNull { ProgressZones.matches(ProgressZone.NeedsRetry, progressById[it.id]) }
            ?: questions.firstOrNull { ProgressZones.matches(ProgressZone.Unseen, progressById[it.id]) }
            ?: questions.firstOrNull()
    }

    fun isCorrect(question: Question, selectedKeys: Set<String>): Boolean =
        selectedKeys == question.answerKeys.toSet()
}
