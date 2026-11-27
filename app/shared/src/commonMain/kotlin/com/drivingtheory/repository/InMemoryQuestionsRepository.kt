package com.drivingtheory.repository

import com.drivingtheory.model.Category
import com.drivingtheory.model.Question

class InMemoryQuestionsRepository(
    questions: List<Question>,
    categories: List<Category>,
) : QuestionsRepository {
    private val allQuestions = questions.toList()
    private val allCategories = categories.toList()
    private val byId = allQuestions.associateBy { it.id }
    private val byCategory = allQuestions.groupBy { it.categoryId }

    override suspend fun getQuestions(): List<Question> = allQuestions

    override suspend fun getQuestionsByCategory(category: Category): List<Question> =
        byCategory[category.id].orEmpty()

    override suspend fun getQuestionById(id: String): Question? = byId[id]

    override suspend fun getCategories(): List<Category> = allCategories
}
