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

data class HomeUiState(
    val summary: ProgressSummary? = null,
    val isLoading: Boolean = true,
    val selectedDestination: String? = null,
    val licenseClass: String? = null,
    val questionLanguage: Language? = null,
    val themeCount: Int = 0,
    val chapterCount: Int = 0,
    val resume: HomeResume? = null,
)
