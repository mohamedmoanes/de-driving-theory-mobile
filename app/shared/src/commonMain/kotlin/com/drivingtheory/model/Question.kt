package com.drivingtheory.model

import com.drivingtheory.platform.StringResolver

data class Question(
    val id: String,
    val themeId: String,
    val chapterId: String,
    val part1: Boolean,
    val licenses: List<String>,
    val textKey: String,
    val optionKeys: List<String>,
    val answerKeys: List<String>,
    val explanationKey: String,
    val image: String? = null,
    val imageUrls: List<String> = emptyList(),
    val videoUrls: List<String> = emptyList(),
    val answerType: AnswerType = AnswerType.Options,
    val points: Int = 0,
) {
    fun text(resolver: StringResolver, language: Language): String = resolver.resolve(textKey, language)

    fun options(resolver: StringResolver, language: Language): List<String> =
        optionKeys.map { resolver.resolve(it, language) }

    fun correctAnswers(resolver: StringResolver, language: Language): List<String> =
        answerKeys.map { resolver.resolve(it, language) }

    fun explanation(resolver: StringResolver, language: Language): String =
        resolver.resolve(explanationKey, language)
}
