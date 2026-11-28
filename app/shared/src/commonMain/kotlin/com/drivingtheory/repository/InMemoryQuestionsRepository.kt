package com.drivingtheory.repository

import com.drivingtheory.model.Chapter
import com.drivingtheory.model.Question
import com.drivingtheory.model.Theme
import com.drivingtheory.model.inClass

class InMemoryQuestionsRepository(
    themes: List<Theme>,
    questions: List<Question>,
) : QuestionsRepository {
    private val allThemes = themes.toList()
    private val allQuestions = questions.toList()
    private val byId = allQuestions.associateBy { it.id }
    private val byChapter = allQuestions.groupBy { it.chapterId }

    override suspend fun getThemes(): List<Theme> = allThemes

    override suspend fun getChapters(theme: Theme): List<Chapter> = theme.chapters

    override suspend fun getQuestions(): List<Question> = allQuestions

    override suspend fun getQuestionsByThemeAndClass(themeId: String, licenseClass: String): List<Question> =
        allQuestions.filter { it.themeId == themeId && inClass(it, licenseClass) }

    override suspend fun getQuestionsByChapter(chapter: Chapter): List<Question> =
        byChapter[chapter.id].orEmpty()

    override suspend fun getQuestionsByChapterAndClass(chapter: Chapter, licenseClass: String): List<Question> =
        byChapter[chapter.id].orEmpty().filter { inClass(it, licenseClass) }

    override suspend fun getQuestionsByChapterIdAndClass(chapterId: String, licenseClass: String): List<Question> =
        byChapter[chapterId].orEmpty().filter { inClass(it, licenseClass) }

    override suspend fun getQuestionById(id: String): Question? = byId[id]

    override suspend fun getQuestionsByClass(licenseClass: String): List<Question> =
        allQuestions.filter { inClass(it, licenseClass) }
}
