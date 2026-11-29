package com.moanes.drivingtheory

import com.drivingtheory.model.Language

data class SettingsUiState(
    val appLanguage: Language = Language.English,
    val questionLanguage: Language = Language.English,
    val licenseClass: String = "B",
)
