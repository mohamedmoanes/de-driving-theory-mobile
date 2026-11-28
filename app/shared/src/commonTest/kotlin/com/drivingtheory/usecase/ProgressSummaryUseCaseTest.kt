package com.drivingtheory.usecase

import com.drivingtheory.model.Chapter
import com.drivingtheory.model.Language
import com.drivingtheory.model.Question
import com.drivingtheory.model.Theme
import com.drivingtheory.repository.InMemoryProgressRepository
import com.drivingtheory.repository.InMemoryQuestionsRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ProgressSummaryUseCaseTest {
    private val chapter = Chapter(
        id = "1.1.01",
        nameKey = "chapter_1_1_01_text",
        path = "1.1.01.json",
        questionCount = 3,
        imageCount = 0,
        videoCount = 0,
        checksum = "hash",
    )
    private val theme = Theme(
        id = "1.1",
        nameKey = "theme_1_1_text",
        chapters = listOf(chapter),
    )

    private fun question(id: String, part1: Boolean, licenses: List<String>) = Question(
        id = id,
        themeId = "1.1",
        chapterId = chapter.id,
        part1 = part1,
        licenses = licenses,
        textKey = "${id}_text",
        optionKeys = listOf("${id}_option_1"),
        answerKeys = listOf("${id}_answer_1"),
        explanationKey = "${id}_explanation",
    )

    private val part1Correct = question("1.1.01-001", part1 = true, licenses = emptyList())
    private val part1Wrong = question("1.1.01-002", part1 = true, licenses = emptyList())
    private val classA = question("1.1.01-003", part1 = false, licenses = listOf("A"))

    private suspend fun summary(licenseClass: String): ProgressSummary {
        val questions = InMemoryQuestionsRepository(
            listOf(theme),
            listOf(part1Correct, part1Wrong, classA),
        )
        val progress = InMemoryProgressRepository()
        progress.recordAnswer(part1Correct.id, correct = true)
        progress.recordAnswer(part1Wrong.id, correct = false)
        return ProgressSummaryUseCase(questions, progress)(licenseClass)
    }

    @Test
    fun summarizesSelectedClass() = runTest {
        val result = summary("B")
        assertEquals(2, result.total)
        assertEquals(2, result.answered)
        assertEquals(0, result.unseen)
        assertEquals(1, result.neverCorrect)
        assertEquals(1, result.needsRetry)
        assertEquals(1, result.mastered)
    }

    @Test
    fun countsUnseenQuestionsInOtherClass() = runTest {
        val result = summary("A")
        assertEquals(3, result.total)
        assertEquals(2, result.answered)
        assertEquals(1, result.unseen)
        assertEquals(2, result.neverCorrect)
    }
}
