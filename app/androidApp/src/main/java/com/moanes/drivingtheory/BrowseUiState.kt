package com.moanes.drivingtheory

import com.drivingtheory.usecase.ProgressSummary

enum class BrowseMode {
    Themes,
    Chapters,
}

enum class BrowseFilter {
    All,
    Review,
    Mastered,
}

data class BrowseChapterRow(
    val id: String,
    val themeId: String,
    val number: String,
    val name: String,
    val questionCount: Int,
    val solvedCount: Int,
    val flaggedCount: Int,
    val masteryPercent: Int,
)

data class BrowseThemeRow(
    val id: String,
    val number: String,
    val name: String,
    val questionCount: Int,
    val chapterCount: Int,
    val masteryPercent: Int,
    val chapters: List<BrowseChapterRow>,
)

data class BrowseUiState(
    val mode: BrowseMode = BrowseMode.Themes,
    val themes: List<BrowseThemeRow> = emptyList(),
    val licenseClass: String = "B",
    val summary: ProgressSummary? = null,
    val isLoading: Boolean = true,
)
