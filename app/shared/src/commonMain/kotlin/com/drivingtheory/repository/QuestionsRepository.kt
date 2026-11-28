package com.drivingtheory.repository

import com.drivingtheory.model.Chapter
import com.drivingtheory.model.Question

interface QuestionsRepository {
    suspend fun getQuestions(): List<Question>
    suspend fun getQuestionsByChapter(chapter: Chapter): List<Question>
    suspend fun getQuestionById(id: String): Question?
    suspend fun getChapters(): List<Chapter>
}
