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

data class QuestionRow(
    val id: String,
    val title: String,
    val chapterName: String,
    val points: Int,
    val status: QuestionListStatus,
)

data class QuestionsListUiState(
    val items: ImmutableList<QuestionRow> = persistentListOf(),
    val allCount: Int = 0,
    val needsRetryCount: Int = 0,
    val unseenCount: Int = 0,
    val masteredCount: Int = 0,
    val search: String = "",
    val filter: QuestionsListFilter = QuestionsListFilter.All,
    val isLoading: Boolean = true,
)
