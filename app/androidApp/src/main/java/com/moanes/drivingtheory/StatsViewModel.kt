package com.moanes.drivingtheory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drivingtheory.model.Language
import com.drivingtheory.platform.StringResolver
import com.drivingtheory.repository.ProgressRepository
import com.drivingtheory.repository.QuestionsRepository
import com.drivingtheory.repository.SettingsStore
import com.drivingtheory.usecase.ProgressSummaryUseCase
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class StatsViewModel(
    private val summaryUseCase: ProgressSummaryUseCase,
    private val progressRepository: ProgressRepository,
    private val questionsRepository: QuestionsRepository,
    private val settings: SettingsStore,
    private val resolver: StringResolver,
) : ViewModel() {
    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val licenseClass = settings.licenseClass() ?: "B"
            val language = settings.questionLanguage() ?: Language.English
            val summary = summaryUseCase(licenseClass)
            val questions = questionsRepository.getQuestionsByClass(licenseClass)
            val progressById = progressRepository.getAllProgress().associateBy { it.questionId }
            val themeNames = questionsRepository.getThemes().associate {
                it.id to resolver.resolve(it.nameKey, language)
            }

            val classProgress = questions.mapNotNull { progressById[it.id] }
            val attempts = classProgress.sumOf { it.correctCount + it.incorrectCount }
            val correctAnswers = classProgress.sumOf { it.correctCount }
            val wrongAnswers = classProgress.sumOf { it.incorrectCount }
            val totalAnswers = correctAnswers + wrongAnswers
            val cleanFirstTry = classProgress.count {
                it.everCorrect && it.incorrectCount == 0 && it.correctCount > 0
            }
            val clearedViaRetries = classProgress.count { it.everCorrect && it.incorrectCount > 0 }
            val solved = classProgress.filter { it.everCorrect }
            val solvedCount = solved.size

            fun bucketCount(predicate: (com.drivingtheory.model.QuestionProgress) -> Boolean): Int =
                solved.count(predicate)

            fun percent(count: Int): Int =
                if (solvedCount == 0) 0 else count * 100 / solvedCount

            val buckets = listOf(
                StatsAttemptBucket(
                    key = StatsAttemptBucketKey.First,
                    count = bucketCount { it.incorrectCount == 0 },
                    percent = percent(bucketCount { it.incorrectCount == 0 }),
                ),
                StatsAttemptBucket(
                    key = StatsAttemptBucketKey.Second,
                    count = bucketCount { it.incorrectCount == 1 },
                    percent = percent(bucketCount { it.incorrectCount == 1 }),
                ),
                StatsAttemptBucket(
                    key = StatsAttemptBucketKey.Later,
                    count = bucketCount { it.incorrectCount >= 2 },
                    percent = percent(bucketCount { it.incorrectCount >= 2 }),
                ),
            )

            val themes = questions.groupBy { it.themeId }.mapNotNull { (themeId, themeQuestions) ->
                val name = themeNames[themeId] ?: return@mapNotNull null
                val themeProgress = themeQuestions.mapNotNull { progressById[it.id] }
                StatsThemeRow(
                    id = themeId,
                    name = name,
                    masteryPercent = if (themeQuestions.isEmpty()) {
                        0
                    } else {
                        themeProgress.count { it.everCorrect } * 100 / themeQuestions.size
                    },
                    averageAttempts = if (themeQuestions.isEmpty()) {
                        0f
                    } else {
                        themeProgress.sumOf { it.correctCount + it.incorrectCount }
                            .toFloat() / themeQuestions.size
                    },
                )
            }.sortedByDescending { it.masteryPercent }

            val mostRetried = questions.mapNotNull { question ->
                val progress = progressById[question.id] ?: return@mapNotNull null
                if (progress.incorrectCount == 0) return@mapNotNull null
                val dots = List(progress.incorrectCount) { true } +
                    List(progress.correctCount) { false }
                StatsRetriedRow(
                    id = question.id,
                    title = resolver.resolve(question.textKey, language),
                    attemptCount = progress.correctCount + progress.incorrectCount,
                    failedCount = progress.incorrectCount,
                    solvedAt = progress.correctCount + progress.incorrectCount,
                    dots = dots.toImmutableList(),
                )
            }.sortedByDescending { it.failedCount }.take(3)

            _uiState.value = StatsUiState(
                licenseClass = licenseClass,
                total = summary.total,
                answered = summary.answered,
                mastered = summary.mastered,
                masteryPercent = if (summary.total == 0) 0 else summary.mastered * 100 / summary.total,
                attempts = attempts,
                velocity = if (summary.answered == 0) 0f else attempts.toFloat() / summary.answered,
                correctAnswers = correctAnswers,
                wrongAnswers = wrongAnswers,
                correctPercent = if (totalAnswers == 0) 0 else correctAnswers * 100 / totalAnswers,
                wrongPercent = if (totalAnswers == 0) 0 else wrongAnswers * 100 / totalAnswers,
                cleanFirstTry = cleanFirstTry,
                clearedViaRetries = clearedViaRetries,
                solvedCount = solvedCount,
                buckets = buckets.toImmutableList(),
                themes = themes.toImmutableList(),
                mostRetried = mostRetried.toImmutableList(),
                needsRetryCount = summary.needsRetry,
                isLoading = false,
            )
        }
    }
}
