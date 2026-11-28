package com.moanes.drivingtheory

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import com.drivingtheory.model.Language
import com.drivingtheory.repository.SettingsStore
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val INTRO_STEP_COUNT = 3

class IntroViewModel(
    private val settings: SettingsStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<IntroUiState> = _uiState.asStateFlow()

    fun selectAppLanguage(language: Language) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.code))
        _uiState.update { state ->
            val questionLanguage = if (state.matchExam) language else state.questionLanguage
            if (state.matchExam) {
                settings.setQuestionLanguage(language)
            }
            state.copy(appLanguage = language, questionLanguage = questionLanguage)
        }
    }

    fun setMatchExam(enabled: Boolean) {
        _uiState.update { state ->
            val questionLanguage = if (enabled) state.appLanguage else state.questionLanguage
            if (enabled) {
                settings.setQuestionLanguage(state.appLanguage)
            }
            state.copy(matchExam = enabled, questionLanguage = questionLanguage)
        }
    }

    fun selectQuestionLanguage(language: Language) {
        settings.setQuestionLanguage(language)
        _uiState.update { it.copy(questionLanguage = language) }
    }

    fun selectClass(licenseClass: String) {
        settings.setLicenseClass(licenseClass)
        _uiState.update { it.copy(licenseClass = licenseClass) }
    }

    fun confirmClass() {
        val selected = _uiState.value.licenseClass ?: "B"
        selectClass(selected)
    }

    fun nextStep() {
        _uiState.update { state ->
            val next = (state.step + 1).coerceAtMost(INTRO_STEP_COUNT - 1)
            state.copy(step = next, progress = (next + 1) / INTRO_STEP_COUNT.toFloat())
        }
    }

    fun previousStep() {
        _uiState.update { state ->
            val previous = (state.step - 1).coerceAtLeast(0)
            state.copy(step = previous, progress = (previous + 1) / INTRO_STEP_COUNT.toFloat())
        }
    }

    private fun initialState(): IntroUiState {
        val app = appLanguage()
        val savedQuestion = settings.questionLanguage()
        val match = savedQuestion == null || savedQuestion == app
        return IntroUiState(
            appLanguage = app,
            questionLanguage = savedQuestion ?: app,
            licenseClass = settings.licenseClass(),
            matchExam = match,
            introComplete = settings.isIntroComplete(),
            progress = 1f / INTRO_STEP_COUNT,
        )
    }

    private fun appLanguage(): Language {
        val code = AppCompatDelegate.getApplicationLocales().get(0)?.language
            ?: Locale.getDefault().language
        return Language.entries.firstOrNull { it.code == code.lowercase(Locale.ROOT) } ?: Language.English
    }
}
