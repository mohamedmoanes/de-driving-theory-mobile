package com.moanes.drivingtheory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drivingtheory.model.Language
import com.drivingtheory.model.ProgressZone
import com.drivingtheory.model.ProgressZones
import com.drivingtheory.model.Question
import com.drivingtheory.model.QuestionProgress
import com.drivingtheory.platform.StringResolver
import com.drivingtheory.repository.ProgressRepository
import com.drivingtheory.repository.QuestionsRepository
import com.drivingtheory.repository.SettingsStore
import com.drivingtheory.usecase.ProgressSummaryUseCase
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BrowseViewModel(
    private val questionsRepository: QuestionsRepository,
    private val resolver: StringResolver,
    private val settings: SettingsStore,
    private val progressRepository: ProgressRepository,
    private val progressSummaryUseCase: ProgressSummaryUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val mode = savedStateHandle.get<String>(EXTRA_BROWSE_MODE)
        ?.let { name -> BrowseMode.entries.firstOrNull { it.name == name } }
        ?: BrowseMode.Themes
    private val _uiState = MutableStateFlow(BrowseUiState(mode = mode))
    val uiState: StateFlow<BrowseUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val language = settings.questionLanguage() ?: Language.English
            val licenseClass = settings.licenseClass() ?: "B"
            val summary = progressSummaryUseCase(licenseClass)
            val progressById = progressRepository.getAllProgress().associateBy { it.questionId }
            val themes = questionsRepository.getThemes().mapNotNull { theme ->
                val themeQuestions = questionsRepository.getQuestionsByThemeAndClass(theme.id, licenseClass)
                val counts = themeQuestions.groupingBy { it.chapterId }.eachCount()
                val chapters = questionsRepository.getChapters(theme)
                    .filter { counts.containsKey(it.id) }
                    .map { chapter ->
                        val chapterQuestions = themeQuestions.filter { it.chapterId == chapter.id }
                        BrowseChapterRow(
                            id = chapter.id,
                            themeId = theme.id,
                            number = chapter.id,
                            name = resolver.resolve(chapter.nameKey, language),
                            questionCount = chapterQuestions.size,
                            solvedCount = chapterQuestions.count { progressById.containsKey(it.id) },
                            flaggedCount = chapterQuestions.count {
                                ProgressZones.matches(ProgressZone.NeedsRetry, progressById[it.id])
                            },
                            masteryPercent = chapterQuestions.masteryPercent(progressById),
                        )
                    }
                if (chapters.isEmpty()) {
                    null
                } else {
                    BrowseThemeRow(
                        id = theme.id,
                        number = theme.id,
                        name = resolver.resolve(theme.nameKey, language),
                        questionCount = themeQuestions.size,
                        chapterCount = chapters.size,
                        masteryPercent = themeQuestions.masteryPercent(progressById),
                        chapters = chapters.toImmutableList(),
                    )
                }
            }
            _uiState.value = BrowseUiState(
                mode = mode,
                themes = themes.toImmutableList(),
                licenseClass = licenseClass,
                summary = summary,
                isLoading = false,
            )
        }
    }

    private fun List<Question>.masteryPercent(progressById: Map<String, QuestionProgress>): Int =
        if (isEmpty()) {
            0
        } else {
            count { ProgressZones.matches(ProgressZone.Mastered, progressById[it.id]) } * 100 / size
        }
}
