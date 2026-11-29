package com.drivingtheory.usecase

import com.drivingtheory.model.Question

data class ExamQuestion(
    val question: Question,
    val selectedKeys: Set<String> = emptySet(),
    val inputValue: String = "",
    val correct: Boolean? = null,
)

data class ExamAttempt(
    val id: String,
    val questions: List<ExamQuestion>,
    val durationSeconds: Int,
    val elapsedSeconds: Int = 0,
    val currentIndex: Int = 0,
    val finished: Boolean = false,
) {
    val answeredCount: Int get() = questions.count { it.correct != null }
    val correctCount: Int get() = questions.count { it.correct == true }
    val missedCount: Int get() = questions.count { it.correct == false }
    val skippedCount: Int get() = questions.count { it.correct == null && it.selectedKeys.isEmpty() && it.inputValue.isBlank() }
    val faultPoints: Int get() = questions.sumOf { exam ->
        when (exam.correct) {
            false -> exam.question.points.coerceAtLeast(1)
            null -> 1
            true -> 0
        }
    }
    val maxFaultPoints: Int = 10
    val passed: Boolean get() = faultPoints <= maxFaultPoints
    val scorePercent: Int get() = if (questions.isEmpty()) 0 else correctCount * 100 / questions.size
}

class ExamSessionUseCase {
    fun buildExam(questions: List<Question>, count: Int = 30, durationSeconds: Int = 45 * 60): ExamAttempt =
        ExamAttempt(
            id = "${System.currentTimeMillis()}",
            questions = questions.shuffled().take(count).map { ExamQuestion(it) },
            durationSeconds = durationSeconds,
        )

    fun isCorrect(question: Question, selectedKeys: Set<String>): Boolean =
        selectedKeys == question.answerKeys.toSet()
}
