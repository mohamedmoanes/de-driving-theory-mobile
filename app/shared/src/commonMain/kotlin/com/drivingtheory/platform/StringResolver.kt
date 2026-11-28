package com.drivingtheory.platform

import com.drivingtheory.model.Language

interface StringResolver {
    fun resolve(key: String, language: Language): String
}
