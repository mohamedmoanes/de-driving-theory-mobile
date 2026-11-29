package com.moanes.drivingtheory

import com.drivingtheory.model.AnswerType
import com.drivingtheory.model.Question
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

data class ExamOption(
    val key: String,
    val label: String,
)

data class ExamUiState(
    val question: Question? = null,
    val index: Int = 0,
    val total: Int = 0,
    val questionText: String = "",
    val themeLabel: String = "",
    val answerType: AnswerType = AnswerType.Options,
    val options: ImmutableList<ExamOption> = persistentListOf(),
    val answerKeys: ImmutableList<String> = persistentListOf(),
    val selectedKeys: ImmutableSet<String> = persistentSetOf(),
    val inputValue: String = "",
    val remainingSeconds: Int = 0,
    val elapsedSeconds: Int = 0,
    val faultPoints: Int = 0,
    val maxFaultPoints: Int = 10,
    val answeredIndexes: ImmutableSet<Int> = persistentSetOf(),
    val markedIndexes: ImmutableSet<Int> = persistentSetOf(),
    val isReviewing: Boolean = false,
    val isLoading: Boolean = true,
)
