package com.moanes.drivingtheory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drivingtheory.model.Language
import com.drivingtheory.platform.StringResolver
import com.drivingtheory.repository.ExamAttemptRepository
import com.drivingtheory.repository.ProgressRepository
import com.drivingtheory.repository.QuestionsRepository
import com.drivingtheory.repository.SettingsStore
import com.drivingtheory.usecase.ExamAttempt
import com.drivingtheory.usecase.ExamSessionUseCase
import com.drivingtheory.usecase.QuizScope
import com.drivingtheory.usecase.QuizSessionUseCase
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ExamViewModel(
    private val examUseCase: ExamSessionUseCase,
    private val quizUseCase: QuizSessionUseCase,
    private val questionsRepository: QuestionsRepository,
    private val progressRepository: ProgressRepository,
    private val examAttemptRepository: ExamAttemptRepository,
    private val settings: SettingsStore,
    private val resolver: StringResolver,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val retryQuestionIds = savedStateHandle.get<Array<String>>(EXTRA_EXAM_QUESTION_IDS)?.toList().orEmpty()
    private val _uiState = MutableStateFlow(ExamUiState())
    val uiState: StateFlow<ExamUiState> = _uiState.asStateFlow()

    private val _finishEvent = MutableSharedFlow<String>()
    val finishEvent = _finishEvent.asSharedFlow()

    private var attemptId: String? = null
    private var themeLabels: Map<String, String> = emptyMap()
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            val licenseClass = settings.licenseClass() ?: "B"
            val language = settings.questionLanguage() ?: Language.English
            themeLabels = questionsRepository.getThemes().associate {
                it.id to resolver.resolve(it.nameKey, language)
            }
            val questions = if (retryQuestionIds.isEmpty()) {
                quizUseCase.questionsFor(QuizScope(licenseClass))
            } else {
                questionsRepository.getQuestions().filter { it.id in retryQuestionIds }
            }
            val attempt = examUseCase.buildExam(questions)
            attemptId = attempt.id
            examAttemptRepository.save(attempt)
            startTimer()
            bind()
        }
    }

    fun toggleOption(key: String) {
        val id = attemptId ?: return
        val attempt = examAttemptRepository.get(id) ?: return
        val index = attempt.currentIndex
        val question = attempt.questions[index]
        if (question.correct != null) return
        val selected = if (key in question.selectedKeys) question.selectedKeys - key else question.selectedKeys + key
        examAttemptRepository.save(
            attempt.copy(
                questions = attempt.questions.updateAt(index) { it.copy(selectedKeys = selected) },
            ),
        )
        bind()
    }

    fun setInput(value: String) {
        val id = attemptId ?: return
        val attempt = examAttemptRepository.get(id) ?: return
        val index = attempt.currentIndex
        examAttemptRepository.save(
            attempt.copy(
                questions = attempt.questions.updateAt(index) { it.copy(inputValue = value) },
            ),
        )
        bind()
    }

    fun toggleMark() {
        val id = attemptId ?: return
        val attempt = examAttemptRepository.get(id) ?: return
        val index = attempt.currentIndex
        val marked = if (index in _uiState.value.markedIndexes) {
            _uiState.value.markedIndexes - index
        } else {
            _uiState.value.markedIndexes + index
        }
        _uiState.update { it.copy(markedIndexes = marked.toImmutableSet()) }
    }

    fun saveAndNext() {
        val id = attemptId ?: return
        val attempt = examAttemptRepository.get(id) ?: return
        val index = attempt.currentIndex
        val question = attempt.questions[index]
        val correct = if (question.question.answerType == com.drivingtheory.model.AnswerType.Options) {
            examUseCase.isCorrect(question.question, question.selectedKeys)
        } else {
            val expected = question.question.answerKeys.firstOrNull()?.let {
                resolver.resolve(it, settings.questionLanguage() ?: Language.English)
            }
            question.inputValue.trim().equals(expected?.trim(), ignoreCase = true)
        }
        viewModelScope.launch {
            progressRepository.recordAnswer(question.question.id, correct)
        }
        val updated = attempt.copy(
            questions = attempt.questions.updateAt(index) { it.copy(correct = correct) },
            currentIndex = (index + 1).coerceAtMost(attempt.questions.lastIndex),
        )
        examAttemptRepository.save(updated)
        if (index == attempt.questions.lastIndex) {
            submit()
            return
        }
        bind()
    }

    fun previousQuestion() {
        navigateTo(-1)
    }

    fun nextQuestion() {
        navigateTo(1)
    }

    fun goTo(index: Int) {
        val id = attemptId ?: return
        val attempt = examAttemptRepository.get(id) ?: return
        if (index !in attempt.questions.indices) return
        examAttemptRepository.save(attempt.copy(currentIndex = index))
        bind()
    }

    fun toggleReview() {
        _uiState.update { it.copy(isReviewing = !it.isReviewing) }
    }

    fun submit() {
        val id = attemptId ?: return
        val attempt = examAttemptRepository.get(id) ?: return
        examAttemptRepository.save(attempt.copy(finished = true))
        timerJob?.cancel()
        viewModelScope.launch { _finishEvent.emit(id) }
    }

    private fun navigateTo(offset: Int) {
        val id = attemptId ?: return
        val attempt = examAttemptRepository.get(id) ?: return
        val next = attempt.currentIndex + offset
        if (next !in attempt.questions.indices) return
        examAttemptRepository.save(attempt.copy(currentIndex = next))
        bind()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val id = attemptId ?: break
                val attempt = examAttemptRepository.get(id) ?: break
                if (attempt.finished) break
                val elapsed = attempt.elapsedSeconds + 1
                examAttemptRepository.save(attempt.copy(elapsedSeconds = elapsed))
                if (elapsed >= attempt.durationSeconds) {
                    submit()
                    break
                }
                bind()
            }
        }
    }

    private fun bind() {
        val id = attemptId ?: return
        val attempt = examAttemptRepository.get(id) ?: return
        val examQuestion = attempt.questions[attempt.currentIndex]
        val question = examQuestion.question
        val language = settings.questionLanguage() ?: Language.English
        _uiState.update {
            it.copy(
                question = question,
                index = attempt.currentIndex,
                total = attempt.questions.size,
                questionText = resolver.resolve(question.textKey, language),
                themeLabel = themeLabels[question.themeId].orEmpty(),
                answerType = question.answerType,
                options = question.optionKeys.map { key ->
                    ExamOption(key, resolver.resolve(key, language))
                }.toImmutableList(),
                answerKeys = question.answerKeys.toImmutableList(),
                selectedKeys = examQuestion.selectedKeys.toImmutableSet(),
                inputValue = examQuestion.inputValue,
                remainingSeconds = attempt.durationSeconds - attempt.elapsedSeconds,
                elapsedSeconds = attempt.elapsedSeconds,
                faultPoints = attempt.faultPoints,
                maxFaultPoints = attempt.maxFaultPoints,
                answeredIndexes = attempt.questions.mapIndexedNotNull { index, item ->
                    index.takeIf { item.correct != null }
                }.toImmutableSet(),
                isLoading = false,
            )
        }
    }

    private fun <T> List<T>.updateAt(index: Int, transform: (T) -> T): List<T> =
        mapIndexed { i, item -> if (i == index) transform(item) else item }
}
