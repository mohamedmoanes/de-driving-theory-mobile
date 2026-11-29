package com.moanes.drivingtheory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drivingtheory.model.AnswerState
import com.drivingtheory.model.AnswerType
import com.drivingtheory.model.Language
import com.drivingtheory.model.Question
import com.drivingtheory.platform.StringResolver
import com.drivingtheory.repository.ProgressRepository
import com.drivingtheory.repository.SettingsStore
import com.drivingtheory.usecase.QuizScope
import com.drivingtheory.usecase.QuizSessionUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuizNav(
    val themeId: String? = null,
    val chapterId: String? = null,
    val startIndex: Int = 0,
)

class QuizViewModel(
    private val sessionUseCase: QuizSessionUseCase,
    private val progressRepository: ProgressRepository,
    private val resolver: StringResolver,
    private val settings: SettingsStore,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val nav = QuizNav(
        themeId = savedStateHandle.get<String>(EXTRA_THEME_ID),
        chapterId = savedStateHandle.get<String>(EXTRA_CHAPTER_ID),
        startIndex = savedStateHandle.get<Int>(EXTRA_START_INDEX) ?: 0,
    )

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var questions: List<Question> = emptyList()
    private var index = nav.startIndex
    private var language: Language = Language.English
    private val videoViews = mutableMapOf<String, Int>()

    init {
        viewModelScope.launch {
            val scope = QuizScope(
                licenseClass = settings.licenseClass() ?: "B",
                themeId = nav.themeId,
                chapterId = nav.chapterId,
            )
            language = settings.questionLanguage() ?: Language.English
            questions = sessionUseCase.questionsFor(scope)
            index = nav.startIndex.coerceIn(0, questions.lastIndex.coerceAtLeast(0))
            _uiState.value = bind()
        }
    }

    fun nextQuestion() {
        if (index >= questions.lastIndex) {
            return
        }
        index++
        _uiState.value = bind()
    }

    fun toggleOption(key: String) {
        _uiState.update { state ->
            if (state.answerState != QuizAnswerState.Idle) {
                state
            } else {
                val selected = if (key in state.selectedKeys) state.selectedKeys - key else state.selectedKeys + key
                state.copy(selectedKeys = selected)
            }
        }
    }

    fun setInput(value: String) {
        _uiState.update { state ->
            if (state.answerState == QuizAnswerState.Idle) state.copy(inputValue = value) else state
        }
    }

    fun checkAnswer() {
        val state = _uiState.value
        val question = state.question ?: return
        val correct = if (question.answerType == AnswerType.Options) {
            sessionUseCase.isCorrect(question, state.selectedKeys)
        } else {
            val expected = state.answerKeys.firstOrNull()?.let { resolver.resolve(it, language) }
            state.inputValue.trim().equals(expected?.trim(), ignoreCase = true)
        }
        val answerState = if (correct) QuizAnswerState.Correct else QuizAnswerState.Incorrect
        val answer = if (correct) AnswerState.Correct else AnswerState.Incorrect

        viewModelScope.launch {
            progressRepository.recordAnswer(question.id, correct)
            _uiState.update {
                it.copy(answerState = answerState, lastAnswerState = answer)
            }
        }
    }

    fun recordVideoView(url: String) {
        videoViews[url] = videoViews.getOrDefault(url, 0) + 1
        _uiState.update { it.copy(videoViews = videoViews.toMap()) }
    }

    private fun bind(): QuizUiState {
        if (questions.isEmpty()) {
            return QuizUiState(isLoading = false)
        }
        val question = questions[index]
        return QuizUiState(
            question = question,
            index = index,
            total = questions.size,
            questionText = resolver.resolve(question.textKey, language),
            options = question.optionKeys.map { key ->
                QuizOption(key = key, label = resolver.resolve(key, language))
            },
            answerKeys = question.answerKeys,
            explanation = resolver.resolve(question.explanationKey, language),
            videoViews = videoViews.toMap(),
            isLoading = false,
        )
    }
}
