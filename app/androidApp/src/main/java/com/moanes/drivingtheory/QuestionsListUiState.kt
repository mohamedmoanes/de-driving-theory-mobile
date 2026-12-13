package com.moanes.drivingtheory

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

enum class QuestionListStatus {
    Unseen,
    NeedsRetry,
    Mastered,
    Practiced,
}

enum class QuestionsListFilter {
    All,
    NeedsRetry,
    Unseen,
    Mastered,
}

enum class QuestionsListMediaFilter {
    All,
    Image,
    Video,
}

enum class QuestionsListSort {
    Default,
    PointsAscending,
    PointsDescending,
}

data class QuestionRow(
    val id: String,
    val title: String,
    val chapterName: String,
    val points: Int,
    val status: QuestionListStatus,
    val hasImage: Boolean,
    val hasVideo: Boolean,
)

data class QuestionsListUiState(
    val items: ImmutableList<QuestionRow> = persistentListOf(),
    val allCount: Int = 0,
    val needsRetryCount: Int = 0,
    val unseenCount: Int = 0,
    val masteredCount: Int = 0,
    val imageCount: Int = 0,
    val videoCount: Int = 0,
    val search: String = "",
    val filter: QuestionsListFilter = QuestionsListFilter.All,
    val mediaFilter: QuestionsListMediaFilter = QuestionsListMediaFilter.All,
    val pointsFilter: Int? = null,
    val sort: QuestionsListSort = QuestionsListSort.Default,
    val isLoading: Boolean = true,
)
