package com.moanes.drivingtheory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drivingtheory.model.Language
import com.drivingtheory.platform.StringResolver
import com.drivingtheory.repository.ExamAttemptRepository
import com.drivingtheory.repository.QuestionsRepository
import com.drivingtheory.repository.SettingsStore
import com.drivingtheory.usecase.ExamAttempt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ExamReviewRow(
    val id: String,
    val number: Int,
    val themeLabel: String,
    val questionText: String,
    val imageUrl: String?,
    val yourAnswer: String,
    val correctAnswer: String,
    val explanation: String,
    val correct: Boolean,
)

data class ExamResultUiState(
    val attempt: ExamAttempt? = null,
    val reviewRows: ImmutableList<ExamReviewRow> = persistentListOf(),
    val passed: Boolean = false,
    val scorePercent: Int = 0,
    val correctCount: Int = 0,
    val missedCount: Int = 0,
    val skippedCount: Int = 0,
    val faultPoints: Int = 0,
    val maxFaultPoints: Int = 10,
    val elapsedSeconds: Int = 0,
    val licenseClass: String = "B",
    val isLoading: Boolean = true,
)

class ExamResultViewModel(
    private val examAttemptRepository: ExamAttemptRepository,
    private val questionsRepository: QuestionsRepository,
    private val settings: SettingsStore,
    private val resolver: StringResolver,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val attemptId = savedStateHandle.get<String>(EXTRA_EXAM_ATTEMPT_ID).orEmpty()

    private val _uiState = MutableStateFlow(ExamResultUiState())
    val uiState: StateFlow<ExamResultUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val attempt = examAttemptRepository.get(attemptId)
            if (attempt == null) {
                _uiState.value = _uiState.value.copy(isLoading = false)
                return@launch
            }
            val language = settings.questionLanguage() ?: Language.English
            val themeLabels = questionsRepository.getThemes().associate {
                it.id to resolver.resolve(it.nameKey, language)
            }
            val reviewRows = attempt.questions.mapIndexedNotNull { index, examQuestion ->
                if (examQuestion.correct == true) return@mapIndexedNotNull null
                val question = examQuestion.question
                val yourAnswer = if (question.answerType == com.drivingtheory.model.AnswerType.Options) {
                    val selected = examQuestion.selectedKeys.firstOrNull()
                    selected?.let { resolver.resolve(it, language) }.orEmpty()
                } else {
                    examQuestion.inputValue
                }
                ExamReviewRow(
                    id = question.id,
                    number = index + 1,
                    themeLabel = themeLabels[question.themeId].orEmpty(),
                    questionText = resolver.resolve(question.textKey, language),
                    imageUrl = question.imageUrls.firstOrNull(),
                    yourAnswer = yourAnswer,
                    correctAnswer = question.answerKeys.joinToString(", ") {
                        resolver.resolve(it, language)
                    },
                    explanation = resolver.resolve(question.explanationKey, language),
                    correct = examQuestion.correct == true,
                )
            }
            _uiState.value = ExamResultUiState(
                attempt = attempt,
                reviewRows = reviewRows.toImmutableList(),
                passed = attempt.passed,
                scorePercent = attempt.scorePercent,
                correctCount = attempt.correctCount,
                missedCount = attempt.missedCount,
                skippedCount = attempt.skippedCount,
                faultPoints = attempt.faultPoints,
                maxFaultPoints = attempt.maxFaultPoints,
                elapsedSeconds = attempt.elapsedSeconds,
                licenseClass = settings.licenseClass() ?: "B",
                isLoading = false,
            )
        }
    }
}
