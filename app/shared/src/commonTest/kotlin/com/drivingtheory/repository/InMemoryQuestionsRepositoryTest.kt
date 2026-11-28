package com.drivingtheory.repository

import com.drivingtheory.model.Chapter
import com.drivingtheory.model.Language
import com.drivingtheory.model.Question
import com.drivingtheory.model.Theme
import com.drivingtheory.model.inClass
import com.drivingtheory.platform.StringResolver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class InMemoryQuestionsRepositoryTest {
    private object KeyResolver : StringResolver {
        override fun resolve(key: String, language: Language): String = "${key}_${language.code}"
    }

    private fun keyFor(id: String): String = "question_" + id.replace('.', '_').replace('-', '_')

    private val chapter1 = Chapter(
        id = "1.1.01",
        nameKey = "chapter_1_1_01_name",
        path = "1.1.01.json",
        questionCount = 1,
        imageCount = 0,
        videoCount = 0,
        checksum = "hash1",
    )
    private val chapter2 = chapter1.copy(
        id = "1.1.02",
        nameKey = "chapter_1_1_02_name",
        path = "1.1.02.json",
        checksum = "hash2",
    )
    private val theme = Theme(
        id = "1.1",
        nameKey = "theme_1_1_name",
        chapters = listOf(chapter1, chapter2),
    )
    private val part1 = question("1.1.01-001", chapter1.id, part1 = true, licenses = emptyList())
    private val classB = question("1.1.02-001", chapter2.id, part1 = false, licenses = listOf("B", "A80"))
    private val questions = listOf(part1, classB)

    private fun question(id: String, chapterId: String, part1: Boolean, licenses: List<String>) = Question(
        id = id,
        themeId = "1.1",
        chapterId = chapterId,
        part1 = part1,
        licenses = licenses,
        textKey = "${keyFor(id)}_text",
        optionKeys = listOf("${keyFor(id)}_option_1", "${keyFor(id)}_option_2"),
        answerKeys = listOf("${keyFor(id)}_answer_1"),
        explanationKey = "${keyFor(id)}_explanation",
    )

    private fun repository() = InMemoryQuestionsRepository(listOf(theme), questions)

    @Test
    fun languageCodesAndSuffixes() {
        assertEquals(Language.German, Language.fromCode("de"))
        assertEquals("_ar", Language.Arabic.suffix)
    }

    @Test
    fun inClassIncludesPart1AndMatchingLicences() {
        assertTrue(inClass(part1, "A"))
        assertTrue(inClass(classB, "B"))
        assertTrue(!inClass(classB, "A"))
    }

    @Test
    fun returnsThemesAndTheirChapters() = runTest {
        assertEquals(listOf(theme), repository().getThemes())
        assertEquals(listOf(chapter1, chapter2), repository().getChapters(theme))
        assertEquals("chapter_1_1_01_name_de", chapter1.name(KeyResolver, Language.German))
    }

    @Test
    fun returnsQuestionsByChapter() = runTest {
        assertEquals(listOf(part1), repository().getQuestionsByChapter(chapter1))
        assertEquals(listOf(classB), repository().getQuestionsByChapter(chapter2))
    }

    @Test
    fun returnsQuestionsByChapterAndClass() = runTest {
        assertEquals(listOf(classB), repository().getQuestionsByChapterAndClass(chapter2, "B"))
        assertEquals(listOf(part1), repository().getQuestionsByChapterAndClass(chapter1, "A"))
        assertTrue(repository().getQuestionsByChapterAndClass(chapter2, "A").isEmpty())
    }

    @Test
    fun returnsQuestionById() = runTest {
        assertEquals(part1, repository().getQuestionById("1.1.01-001"))
        assertNull(repository().getQuestionById("missing"))
    }

    @Test
    fun returnsQuestionsByClass() = runTest {
        assertEquals(questions, repository().getQuestionsByClass("B"))
        assertEquals(listOf(part1), repository().getQuestionsByClass("A"))
        assertEquals("question_1_1_02_001_text_ar", classB.text(KeyResolver, Language.Arabic))
        assertEquals(
            listOf("question_1_1_02_001_answer_1_de"),
            classB.correctAnswers(KeyResolver, Language.German),
        )
    }
}
