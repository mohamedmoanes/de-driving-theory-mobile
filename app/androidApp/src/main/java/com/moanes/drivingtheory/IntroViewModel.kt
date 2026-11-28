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

private const val INTRO_STEP_COUNT = 4
private const val WALKTHROUGH_STEP_INDEX = 3
private const val WALKTHROUGH_PAGE_COUNT = 5

private fun introProgress(step: Int, page: Int): Float =
    if (step == WALKTHROUGH_STEP_INDEX) {
        (page + 1) / WALKTHROUGH_PAGE_COUNT.toFloat()
    } else {
        (step + 1) / INTRO_STEP_COUNT.toFloat()
    }

class IntroViewModel(
    private val settings: SettingsStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        IntroUiState(
            appLanguage = appLanguage(),
            questionLanguage = settings.questionLanguage(),
            licenseClass = settings.licenseClass(),
            introComplete = settings.isIntroComplete(),
            progress = introProgress(step = 0, page = 0),
        ),
    )
    val uiState: StateFlow<IntroUiState> = _uiState.asStateFlow()

    fun selectAppLanguage(language: Language) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.code))
        _uiState.update { state ->
            val nextStep = 1
            state.copy(
                appLanguage = language,
                step = nextStep,
                progress = introProgress(nextStep, state.page),
            )
        }
    }

    fun selectQuestionLanguage(language: Language) {
        settings.setQuestionLanguage(language)
        _uiState.update { state ->
            val nextStep = 2
            state.copy(
                questionLanguage = language,
                step = nextStep,
                progress = introProgress(nextStep, state.page),
            )
        }
    }

    fun selectClass(licenseClass: String) {
        settings.setLicenseClass(licenseClass)
        _uiState.update { state ->
            val nextStep = WALKTHROUGH_STEP_INDEX
            state.copy(
                licenseClass = licenseClass,
                step = nextStep,
                progress = introProgress(nextStep, state.page),
            )
        }
    }

    fun nextPage() {
        _uiState.update { state ->
            val nextPage = state.page + 1
            state.copy(
                page = nextPage,
                progress = introProgress(state.step, nextPage),
            )
        }
    }

    fun previousPage() {
        _uiState.update { state ->
            if (state.page > 0) {
                val nextPage = state.page - 1
                state.copy(
                    page = nextPage,
                    progress = introProgress(state.step, nextPage),
                )
            } else {
                val nextStep = 2
                state.copy(
                    step = nextStep,
                    progress = introProgress(nextStep, state.page),
                )
            }
        }
    }

    fun previousStep() {
        _uiState.update { state ->
            if (state.step > 0) {
                val nextStep = state.step - 1
                state.copy(
                    step = nextStep,
                    progress = introProgress(nextStep, state.page),
                )
            } else {
                state
            }
        }
    }

    private fun appLanguage(): Language {
        val code = AppCompatDelegate.getApplicationLocales().get(0)?.language
            ?: Locale.getDefault().language
        return Language.entries.firstOrNull { it.code == code.lowercase(Locale.ROOT) } ?: Language.English
    }
}
