package com.drivingtheory.repository

import com.drivingtheory.model.Chapter
import com.drivingtheory.model.Question

class InMemoryQuestionsRepository(
    questions: List<Question>,
    chapters: List<Chapter>,
) : QuestionsRepository {
    private val allQuestions = questions.toList()
    private val allChapters = chapters.toList()
    private val byId = allQuestions.associateBy { it.id }
    private val byChapter = allQuestions.groupBy { it.chapterId }

    override suspend fun getQuestions(): List<Question> = allQuestions

    override suspend fun getQuestionsByChapter(chapter: Chapter): List<Question> =
        byChapter[chapter.id].orEmpty()

    override suspend fun getQuestionById(id: String): Question? = byId[id]

    override suspend fun getChapters(): List<Chapter> = allChapters
}
