package com.moanes.drivingtheory

import com.drivingtheory.model.Language
import com.drivingtheory.usecase.ProgressSummary

data class HomeResume(
    val questionId: String,
    val chapterName: String,
    val questionNumber: Int,
    val questionTotal: Int,
    val percent: Int,
)

sealed interface HomeDestination {
    data object AllQuestions : HomeDestination
    data object Themes : HomeDestination
    data object Chapters : HomeDestination
    data object Mistakes : HomeDestination
    data object Exam : HomeDestination
    data object Stats : HomeDestination
    data object KnowledgeBase : HomeDestination
    data class Resume(val questionId: String) : HomeDestination
}

data class HomeUiState(
    val summary: ProgressSummary? = null,
    val isLoading: Boolean = true,
    val showKnowledgePlaceholder: Boolean = false,
    val licenseClass: String? = null,
    val questionLanguage: Language? = null,
    val themeCount: Int = 0,
    val chapterCount: Int = 0,
    val resume: HomeResume? = null,
)
