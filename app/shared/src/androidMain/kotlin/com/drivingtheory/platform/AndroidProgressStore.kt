package com.drivingtheory.platform

import android.content.Context
import com.drivingtheory.model.AnswerState
import com.drivingtheory.model.QuestionProgress
import com.drivingtheory.repository.ProgressStore

class AndroidProgressStore(context: Context) : ProgressStore {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    override fun load(): Map<String, QuestionProgress> = preferences.all.mapNotNull { (key, value) ->
        if (!key.startsWith(KEY_PREFIX) || value !is String) {
            return@mapNotNull null
        }
        val parts = value.split(DELIMITER)
        if (parts.size != FIELD_COUNT) {
            return@mapNotNull null
        }
        val everCorrect = parts[0].toBooleanStrictOrNull() ?: return@mapNotNull null
        val lastAnswerState = runCatching { AnswerState.valueOf(parts[1]) }.getOrNull() ?: return@mapNotNull null
        val correctCount = parts[2].toIntOrNull() ?: return@mapNotNull null
        val incorrectCount = parts[3].toIntOrNull() ?: return@mapNotNull null
        val questionId = key.removePrefix(KEY_PREFIX)
        questionId to QuestionProgress(
            questionId = questionId,
            everCorrect = everCorrect,
            lastAnswerState = lastAnswerState,
            correctCount = correctCount,
            incorrectCount = incorrectCount,
        )
    }.toMap()

    override fun save(questionId: String, progress: QuestionProgress) {
        val value = listOf(
            progress.everCorrect.toString(),
            progress.lastAnswerState.name,
            progress.correctCount.toString(),
            progress.incorrectCount.toString(),
        ).joinToString(DELIMITER)
        preferences.edit().putString(KEY_PREFIX + questionId, value).apply()
    }

    private companion object {
        const val PREFERENCES = "driving_theory_progress"
        const val KEY_PREFIX = "progress_"
        const val DELIMITER = "|"
        const val FIELD_COUNT = 4
    }
}
