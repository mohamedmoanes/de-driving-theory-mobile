package com.drivingtheory.model

object ProgressZones {
    fun matches(zone: ProgressZone, progress: QuestionProgress?): Boolean = when (zone) {
        ProgressZone.Unseen -> progress == null || progress.correctCount + progress.incorrectCount == 0
        ProgressZone.NeverCorrect -> progress == null || !progress.everCorrect
        ProgressZone.NeedsRetry -> progress?.lastAnswerState == AnswerState.Incorrect
        ProgressZone.Mastered -> progress?.lastAnswerState == AnswerState.Correct
    }
}
