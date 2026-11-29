package com.moanes.drivingtheory

import com.drivingtheory.model.AnswerState
import com.drivingtheory.model.Question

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
    val options: List<QuizOption> = emptyList(),
    val answerKeys: List<String> = emptyList(),
    val explanation: String = "",
    val selectedKeys: Set<String> = emptySet(),
    val inputValue: String = "",
    val answerState: QuizAnswerState = QuizAnswerState.Idle,
    val lastAnswerState: AnswerState? = null,
    val videoViews: Map<String, Int> = emptyMap(),
    val isLoading: Boolean = true,
)
