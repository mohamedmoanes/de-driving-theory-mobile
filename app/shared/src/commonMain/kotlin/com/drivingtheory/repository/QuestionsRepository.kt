package com.drivingtheory.repository

import com.drivingtheory.model.Chapter
import com.drivingtheory.model.Question
import com.drivingtheory.model.Theme

interface QuestionsRepository {
    suspend fun getThemes(): List<Theme>
    suspend fun getChapters(theme: Theme): List<Chapter>
    suspend fun getQuestions(): List<Question>
    suspend fun getQuestionsByThemeAndClass(themeId: String, licenseClass: String): List<Question>
    suspend fun getQuestionsByChapter(chapter: Chapter): List<Question>
    suspend fun getQuestionsByChapterAndClass(chapter: Chapter, licenseClass: String): List<Question>
    suspend fun getQuestionsByChapterIdAndClass(chapterId: String, licenseClass: String): List<Question>
    suspend fun getQuestionById(id: String): Question?
    suspend fun getQuestionsByClass(licenseClass: String): List<Question>
}
