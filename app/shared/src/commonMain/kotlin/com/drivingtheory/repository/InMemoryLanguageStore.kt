package com.drivingtheory.repository

import com.drivingtheory.model.Language

class InMemoryLanguageStore : LanguageStore {
    private var language: Language? = null

    override fun load(): Language? = language

    override fun save(language: Language) {
        this.language = language
    }
}
