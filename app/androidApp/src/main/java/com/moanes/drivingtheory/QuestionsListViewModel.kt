package com.moanes.drivingtheory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drivingtheory.model.Language
import com.drivingtheory.model.ProgressZone
import com.drivingtheory.model.ProgressZones
import com.drivingtheory.platform.StringResolver
import com.drivingtheory.repository.ProgressRepository
import com.drivingtheory.repository.QuestionsRepository
import com.drivingtheory.repository.SettingsStore
import com.drivingtheory.usecase.QuizScope
import com.drivingtheory.usecase.QuizSessionUseCase
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuestionsListNav(
    val themeId: String? = null,
    val chapterId: String? = null,
    val filter: QuestionsListFilter? = null,
)

class QuestionsListViewModel(
    private val sessionUseCase: QuizSessionUseCase,
    private val questionsRepository: QuestionsRepository,
    private val progressRepository: ProgressRepository,
    private val resolver: StringResolver,
    private val settings: SettingsStore,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val nav = QuestionsListNav(
        themeId = savedStateHandle.get<String>(EXTRA_THEME_ID),
        chapterId = savedStateHandle.get<String>(EXTRA_CHAPTER_ID),
        filter = savedStateHandle.get<String>(EXTRA_QUESTION_FILTER)
            ?.let { name -> QuestionsListFilter.entries.firstOrNull { it.name == name } },
    )

    private val _uiState = MutableStateFlow(
        QuestionsListUiState(filter = nav.filter ?: QuestionsListFilter.All),
    )
    val uiState: StateFlow<QuestionsListUiState> = _uiState.asStateFlow()

    private var allItems: List<QuestionRow> = emptyList()

    init {
        viewModelScope.launch {
            val questionLanguage = settings.questionLanguage() ?: Language.English
            val scope = QuizScope(
                licenseClass = settings.licenseClass() ?: "B",
                themeId = nav.themeId,
                chapterId = nav.chapterId,
            )
            val chapterNames = questionsRepository.getThemes()
                .flatMap { questionsRepository.getChapters(it) }
                .associate { it.id to resolver.resolve(it.nameKey, questionLanguage) }
            val progressById = progressRepository.getAllProgress().associateBy { it.questionId }
            val questions = sessionUseCase.questionsFor(scope)
            allItems = questions.map { question ->
                val progress = progressById[question.id]
                val status = when {
                    ProgressZones.matches(ProgressZone.NeedsRetry, progress) -> QuestionListStatus.NeedsRetry
                    ProgressZones.matches(ProgressZone.Mastered, progress) -> QuestionListStatus.Mastered
                    ProgressZones.matches(ProgressZone.Unseen, progress) -> QuestionListStatus.Unseen
                    else -> QuestionListStatus.Practiced
                }
                QuestionRow(
                    id = question.id,
                    title = resolver.resolve(question.textKey, questionLanguage),
                    chapterName = chapterNames[question.chapterId].orEmpty(),
                    points = question.points,
                    status = status,
                    hasImage = question.imageUrls.isNotEmpty(),
                    hasVideo = question.videoUrls.isNotEmpty(),
                )
            }
            _uiState.value = QuestionsListUiState(
                filter = nav.filter ?: QuestionsListFilter.All,
                allCount = allItems.size,
                needsRetryCount = allItems.count { it.status == QuestionListStatus.NeedsRetry },
                unseenCount = allItems.count { it.status == QuestionListStatus.Unseen },
                masteredCount = allItems.count { it.status == QuestionListStatus.Mastered },
                imageCount = allItems.count { it.hasImage },
                videoCount = allItems.count { it.hasVideo },
                isLoading = false,
            )
            publish()
        }
    }

    fun setSearch(value: String) {
        _uiState.update { it.copy(search = value) }
        publish()
    }

    fun setFilter(filter: QuestionsListFilter) {
        _uiState.update { it.copy(filter = filter) }
        publish()
    }

    fun setMediaFilter(filter: QuestionsListMediaFilter) {
        _uiState.update { it.copy(mediaFilter = filter) }
        publish()
    }

    fun setPointsFilter(points: Int?) {
        _uiState.update { it.copy(pointsFilter = points) }
        publish()
    }

    fun setSort(sort: QuestionsListSort) {
        _uiState.update { it.copy(sort = sort) }
        publish()
    }

    private fun publish() {
        val state = _uiState.value
        val query = state.search.trim()
        val items = allItems.filter { row ->
            val matchesFilter = when (state.filter) {
                QuestionsListFilter.All -> true
                QuestionsListFilter.NeedsRetry -> row.status == QuestionListStatus.NeedsRetry
                QuestionsListFilter.Unseen -> row.status == QuestionListStatus.Unseen
                QuestionsListFilter.Mastered -> row.status == QuestionListStatus.Mastered
            }
            val matchesMedia = when (state.mediaFilter) {
                QuestionsListMediaFilter.All -> true
                QuestionsListMediaFilter.Image -> row.hasImage
                QuestionsListMediaFilter.Video -> row.hasVideo
            }
            val matchesPoints = state.pointsFilter == null || row.points == state.pointsFilter
            val matchesQuery = query.isEmpty() ||
                row.title.contains(query, ignoreCase = true) ||
                row.id.contains(query, ignoreCase = true)
            matchesFilter && matchesMedia && matchesPoints && matchesQuery
        }
        val sorted = when (state.sort) {
            QuestionsListSort.Default -> items
            QuestionsListSort.PointsAscending -> items.sortedBy { it.points }
            QuestionsListSort.PointsDescending -> items.sortedByDescending { it.points }
        }
        _uiState.update { it.copy(items = sorted.toImmutableList()) }
    }
}
