package com.drivingtheory.repository

import com.drivingtheory.model.Chapter
import com.drivingtheory.model.Question
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class InMemoryQuestionsRepositoryTest {
    private val basics = Chapter("1.1.01", "Basics")
    private val signs = Chapter("2.1.01", "Signs")
    private val questions = listOf(
        Question("1.1.01", "1.1.01", "First question", listOf("Yes", "No"), listOf("Yes")),
        Question("2.1.01", "2.1.01", "Second question", listOf("A", "B"), listOf("B")),
    )

    private fun repository() = InMemoryQuestionsRepository(questions, listOf(basics, signs))

    @Test
    fun returnsAllQuestions() = runTest {
        assertEquals(2, repository().getQuestions().size)
    }

    @Test
    fun returnsQuestionsByChapter() = runTest {
        assertEquals(listOf(questions[1]), repository().getQuestionsByChapter(signs))
    }

    @Test
    fun returnsQuestionById() = runTest {
        assertEquals(questions[0], repository().getQuestionById("1.1.01"))
        assertNull(repository().getQuestionById("missing"))
    }

    @Test
    fun returnsChapters() = runTest {
        assertEquals(listOf(basics, signs), repository().getChapters())
    }
}
