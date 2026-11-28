package com.drivingtheory.repository

import com.drivingtheory.model.AnswerState
import com.drivingtheory.model.ProgressZone
import com.drivingtheory.model.ProgressZones
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ProgressTrackingTest {
    @Test
    fun unansweredQuestionIsUnseenAndNeverCorrect() {
        assertTrue(ProgressZones.matches(ProgressZone.Unseen, null))
        assertTrue(ProgressZones.matches(ProgressZone.NeverCorrect, null))
        assertFalse(ProgressZones.matches(ProgressZone.NeedsRetry, null))
        assertFalse(ProgressZones.matches(ProgressZone.Mastered, null))
    }

    @Test
    fun wrongAnswerIsNeverCorrectAndNeedsRetry() = runTest {
        val repository = InMemoryProgressRepository()
        repository.recordAnswer("1.1.01", correct = false)
        val progress = repository.getProgress("1.1.01")

        assertFalse(ProgressZones.matches(ProgressZone.Unseen, progress))
        assertTrue(ProgressZones.matches(ProgressZone.NeverCorrect, progress))
        assertTrue(ProgressZones.matches(ProgressZone.NeedsRetry, progress))
        assertFalse(ProgressZones.matches(ProgressZone.Mastered, progress))
        assertEquals(0, progress!!.correctCount)
        assertEquals(1, progress.incorrectCount)
    }

    @Test
    fun wrongRetryKeepsEverCorrectAndSetsNeedsRetry() = runTest {
        val repository = InMemoryProgressRepository()
        repository.recordAnswer("1.1.01", correct = true)
        repository.recordAnswer("1.1.01", correct = false)
        val progress = repository.getProgress("1.1.01")

        assertTrue(progress!!.everCorrect)
        assertTrue(ProgressZones.matches(ProgressZone.NeedsRetry, progress))
        assertFalse(ProgressZones.matches(ProgressZone.NeverCorrect, progress))
        assertEquals(1, progress.correctCount)
        assertEquals(1, progress.incorrectCount)
        assertEquals(1, repository.getAllProgress().size)
    }

    @Test
    fun savesEveryAnswerToStore() = runTest {
        val store = InMemoryProgressStore()
        val repository = InMemoryProgressRepository(store)
        repository.recordAnswer("1.1.01", correct = true)
        repository.recordAnswer("1.1.01", correct = false)

        val saved = store.load()
        assertEquals(1, saved.size)
        assertEquals(1, saved["1.1.01"]!!.correctCount)
        assertEquals(1, saved["1.1.01"]!!.incorrectCount)
        assertEquals(AnswerState.Incorrect, saved["1.1.01"]!!.lastAnswerState)
        assertEquals(saved["1.1.01"], InMemoryProgressRepository(store).getProgress("1.1.01"))
    }
}
