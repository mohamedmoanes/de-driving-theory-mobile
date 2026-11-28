package com.moanes.drivingtheory

import com.drivingtheory.model.Language

data class IntroUiState(
    val step: Int = 0,
    val appLanguage: Language = Language.English,
    val questionLanguage: Language? = null,
    val licenseClass: String? = null,
    val matchExam: Boolean = true,
    val introComplete: Boolean = false,
    val progress: Float = 1f / 3f,
)
