package com.drivingtheory.repository

import com.drivingtheory.model.Category
import com.drivingtheory.model.Question
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class InMemoryQuestionsRepositoryTest {
    private val basics = Category("basics", "Basics")
    private val signs = Category("signs", "Signs")
    private val questions = listOf(
        Question("1.1.01", "basics", "First question", listOf("Yes", "No"), listOf("Yes")),
        Question("2.1.01", "signs", "Second question", listOf("A", "B"), listOf("B")),
    )

    private fun repository() = InMemoryQuestionsRepository(questions, listOf(basics, signs))

    @Test
    fun returnsAllQuestions() = runTest {
        assertEquals(2, repository().getQuestions().size)
    }

    @Test
    fun returnsQuestionsByCategory() = runTest {
        assertEquals(listOf(questions[1]), repository().getQuestionsByCategory(signs))
    }

    @Test
    fun returnsQuestionById() = runTest {
        assertEquals(questions[0], repository().getQuestionById("1.1.01"))
        assertNull(repository().getQuestionById("missing"))
    }

    @Test
    fun returnsCategories() = runTest {
        assertEquals(listOf(basics, signs), repository().getCategories())
    }
}
