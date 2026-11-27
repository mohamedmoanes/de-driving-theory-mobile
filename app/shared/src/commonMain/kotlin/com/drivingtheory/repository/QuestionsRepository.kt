package com.drivingtheory.repository

import com.drivingtheory.model.Category
import com.drivingtheory.model.Question

interface QuestionsRepository {
    suspend fun getQuestions(): List<Question>
    suspend fun getQuestionsByCategory(category: Category): List<Question>
    suspend fun getQuestionById(id: String): Question?
    suspend fun getCategories(): List<Category>
}
