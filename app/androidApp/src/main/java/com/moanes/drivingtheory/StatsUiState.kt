package com.moanes.drivingtheory

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

enum class StatsAttemptBucketKey {
    First,
    Second,
    Later,
}

data class StatsAttemptBucket(
    val key: StatsAttemptBucketKey,
    val count: Int,
    val percent: Int,
)

data class StatsThemeRow(
    val id: String,
    val name: String,
    val masteryPercent: Int,
    val averageAttempts: Float,
)

data class StatsRetriedRow(
    val id: String,
    val title: String,
    val attemptCount: Int,
    val failedCount: Int,
    val solvedAt: Int,
    val dots: ImmutableList<Boolean>,
)

data class StatsUiState(
    val licenseClass: String = "B",
    val total: Int = 0,
    val answered: Int = 0,
    val mastered: Int = 0,
    val masteryPercent: Int = 0,
    val attempts: Int = 0,
    val velocity: Float = 0f,
    val correctAnswers: Int = 0,
    val wrongAnswers: Int = 0,
    val correctPercent: Int = 0,
    val wrongPercent: Int = 0,
    val cleanFirstTry: Int = 0,
    val clearedViaRetries: Int = 0,
    val solvedCount: Int = 0,
    val buckets: ImmutableList<StatsAttemptBucket> = persistentListOf(),
    val themes: ImmutableList<StatsThemeRow> = persistentListOf(),
    val mostRetried: ImmutableList<StatsRetriedRow> = persistentListOf(),
    val needsRetryCount: Int = 0,
    val isLoading: Boolean = true,
)
