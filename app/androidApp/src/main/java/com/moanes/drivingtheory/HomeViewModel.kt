package com.moanes.drivingtheory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drivingtheory.model.Language
import com.drivingtheory.platform.StringResolver
import com.drivingtheory.repository.QuestionsRepository
import com.drivingtheory.repository.SettingsStore
import com.drivingtheory.usecase.ProgressSummaryUseCase
import com.drivingtheory.usecase.QuizScope
import com.drivingtheory.usecase.QuizSessionUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val summaryUseCase: ProgressSummaryUseCase,
    private val settings: SettingsStore,
    private val sessionUseCase: QuizSessionUseCase,
    private val questionsRepository: QuestionsRepository,
    private val resolver: StringResolver,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        HomeUiState(
            licenseClass = settings.licenseClass(),
            questionLanguage = settings.questionLanguage(),
        ),
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadSummary()
    }

    fun loadSummary() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val licenseClass = settings.licenseClass() ?: "B"
            val language = settings.questionLanguage() ?: Language.English
            val summary = summaryUseCase(licenseClass)
            val scope = QuizScope(licenseClass)
            val questions = sessionUseCase.questionsFor(scope)
            val nextQuestion = sessionUseCase.nextQuestion(scope)
            val themes = questionsRepository.getThemes()
            val chapterNames = themes
                .flatMap { questionsRepository.getChapters(it) }
                .associate { it.id to resolver.resolve(it.nameKey, language) }
            val resume = nextQuestion?.let { question ->
                val index = questions.indexOfFirst { it.id == question.id }
                val number = if (index >= 0) index + 1 else 1
                HomeResume(
                    questionId = question.id,
                    chapterName = chapterNames[question.chapterId].orEmpty(),
                    questionNumber = number,
                    questionTotal = questions.size,
                    percent = if (questions.isEmpty()) 0 else number * 100 / questions.size,
                )
            }
            _uiState.update {
                it.copy(
                    summary = summary,
                    licenseClass = settings.licenseClass(),
                    questionLanguage = settings.questionLanguage(),
                    themeCount = themes.size,
                    chapterCount = themes.sumOf { theme -> questionsRepository.getChapters(theme).size },
                    resume = resume,
                    isLoading = false,
                )
            }
        }
    }

    fun showKnowledgePlaceholder() {
        _uiState.update { it.copy(showKnowledgePlaceholder = true) }
    }
}
