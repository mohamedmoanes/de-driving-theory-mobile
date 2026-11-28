package com.drivingtheory.repository

import com.drivingtheory.model.Language

interface LanguageStore {
    fun load(): Language?
    fun save(language: Language)
}
