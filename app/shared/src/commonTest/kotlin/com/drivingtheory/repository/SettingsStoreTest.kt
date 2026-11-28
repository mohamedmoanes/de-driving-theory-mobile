package com.drivingtheory.repository

import com.drivingtheory.model.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsStoreTest {
    @Test
    fun startsEmptyAndIncomplete() {
        val store = InMemorySettingsStore()
        assertNull(store.questionLanguage())
        assertNull(store.licenseClass())
        assertFalse(store.isIntroComplete())
    }

    @Test
    fun needsLanguageAndClassToCompleteIntro() {
        val store = InMemorySettingsStore()
        store.setQuestionLanguage(Language.German)
        assertFalse(store.isIntroComplete())
        store.setLicenseClass("B")
        assertTrue(store.isIntroComplete())
    }

    @Test
    fun lastChoiceWins() {
        val store = InMemorySettingsStore()
        store.setQuestionLanguage(Language.Arabic)
        store.setQuestionLanguage(Language.German)
        store.setLicenseClass("A")
        store.setLicenseClass("B")
        assertEquals(Language.German, store.questionLanguage())
        assertEquals("B", store.licenseClass())
    }

    @Test
    fun languageCodesRoundTrip() {
        Language.entries.forEach { assertEquals(it, Language.fromCode(it.code)) }
    }
}
