package com.moanes.drivingtheory

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import com.drivingtheory.model.Language
import com.drivingtheory.repository.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

class SettingsViewModel(
    private val settings: SettingsStore,
) : ViewModel() {
    private val initialAppLanguage = appLanguage()
    private val _uiState = MutableStateFlow(
        SettingsUiState(
            appLanguage = initialAppLanguage,
            questionLanguage = settings.questionLanguage() ?: initialAppLanguage,
            licenseClass = settings.licenseClass() ?: "B",
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun selectAppLanguage(language: Language) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.code))
        _uiState.update { it.copy(appLanguage = language) }
    }

    fun selectQuestionLanguage(language: Language) {
        settings.setQuestionLanguage(language)
        _uiState.update { it.copy(questionLanguage = language) }
    }

    fun selectLicenseClass(licenseClass: String) {
        settings.setLicenseClass(licenseClass)
        _uiState.update { it.copy(licenseClass = licenseClass) }
    }

    private fun appLanguage(): Language {
        val code = AppCompatDelegate.getApplicationLocales().get(0)?.language
            ?: Locale.getDefault().language
        return Language.entries.firstOrNull { it.code == code.lowercase(Locale.ROOT) }
            ?: Language.English
    }
}
