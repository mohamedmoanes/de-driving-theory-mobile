package com.drivingtheory.model

data class QuestionProgress(
    val questionId: String,
    val everCorrect: Boolean,
    val lastAnswerState: AnswerState,
    val correctCount: Int,
    val incorrectCount: Int,
)
