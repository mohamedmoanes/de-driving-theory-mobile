package com.moanes.drivingtheory

import com.drivingtheory.model.AnswerState
import com.drivingtheory.model.Question
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf

enum class QuizAnswerState {
    Idle,
    Correct,
    Incorrect,
}

data class QuizOption(
    val key: String,
    val label: String,
)

data class QuizUiState(
    val question: Question? = null,
    val index: Int = 0,
    val total: Int = 0,
    val questionText: String = "",
    val options: ImmutableList<QuizOption> = persistentListOf(),
    val answerKeys: ImmutableList<String> = persistentListOf(),
    val explanation: String = "",
    val selectedKeys: ImmutableSet<String> = persistentSetOf(),
    val inputValue: String = "",
    val answerState: QuizAnswerState = QuizAnswerState.Idle,
    val lastAnswerState: AnswerState? = null,
    val videoViews: ImmutableMap<String, Int> = persistentMapOf(),
    val videoOpenedKeys: ImmutableSet<String> = persistentSetOf(),
    val isLoading: Boolean = true,
)
