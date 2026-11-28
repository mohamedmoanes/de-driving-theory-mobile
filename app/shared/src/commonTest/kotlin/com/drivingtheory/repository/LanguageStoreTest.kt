package com.drivingtheory.repository

import com.drivingtheory.model.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LanguageStoreTest {
    @Test
    fun startsWithoutSavedLanguage() {
        assertNull(InMemoryLanguageStore().load())
    }

    @Test
    fun savesAndLoadsLanguage() {
        val store = InMemoryLanguageStore()
        store.save(Language.German)
        assertEquals(Language.German, store.load())
    }

    @Test
    fun lastChoiceWins() {
        val store = InMemoryLanguageStore()
        store.save(Language.Arabic)
        store.save(Language.German)
        assertEquals(Language.German, store.load())
    }

    @Test
    fun languageCodesRoundTrip() {
        Language.entries.forEach { assertEquals(it, Language.fromCode(it.code)) }
    }
}
