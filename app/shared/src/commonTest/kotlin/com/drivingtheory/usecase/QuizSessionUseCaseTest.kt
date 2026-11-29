package com.drivingtheory.usecase

import com.drivingtheory.model.AnswerType
import com.drivingtheory.model.Chapter
import com.drivingtheory.model.Question
import com.drivingtheory.model.Theme
import com.drivingtheory.repository.InMemoryProgressRepository
import com.drivingtheory.repository.InMemoryQuestionsRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class QuizSessionUseCaseTest {
    private val chapter = Chapter(
        id = "1.1.01",
        nameKey = "chapter_1_1_01_text",
        path = "1.1.01.json",
        questionCount = 3,
        imageCount = 0,
        videoCount = 0,
        checksum = "hash",
    )
    private val theme = Theme("1.1", "theme_1_1_text", listOf(chapter))

    private fun question(id: String) = Question(
        id = id,
        themeId = "1.1",
        chapterId = chapter.id,
        part1 = true,
        licenses = emptyList(),
        textKey = "${id}_text",
        optionKeys = listOf("${id}_option_1", "${id}_option_2"),
        answerKeys = listOf("${id}_option_1"),
        explanationKey = "${id}_explanation",
        answerType = AnswerType.Options,
    )

    private val unseen = question("1.1.01-001")
    private val needsRetry = question("1.1.01-002")
    private val mastered = question("1.1.01-003")

    private fun session(): Pair<QuizSessionUseCase, InMemoryProgressRepository> {
        val questions = InMemoryQuestionsRepository(listOf(theme), listOf(unseen, needsRetry, mastered))
        val progress = InMemoryProgressRepository()
        return QuizSessionUseCase(questions, progress) to progress
    }

    @Test
    fun needsRetryComesBeforeUnseen() = runTest {
        val (useCase, progress) = session()
        progress.recordAnswer(needsRetry.id, correct = true)
        progress.recordAnswer(needsRetry.id, correct = false)
        progress.recordAnswer(mastered.id, correct = true)

        assertEquals(needsRetry.id, useCase.nextQuestion(QuizScope("B"))?.id)
    }

    @Test
    fun unseenComesBeforeMastered() = runTest {
        val (useCase, progress) = session()
        progress.recordAnswer(mastered.id, correct = true)

        assertEquals(unseen.id, useCase.nextQuestion(QuizScope("B"))?.id)
    }

    @Test
    fun checksSelectedOptionKeys() {
        val (useCase, _) = session()
        assertTrue(useCase.isCorrect(needsRetry, setOf("${needsRetry.id}_option_1")))
        assertFalse(useCase.isCorrect(needsRetry, setOf("${needsRetry.id}_option_2")))
    }
}
