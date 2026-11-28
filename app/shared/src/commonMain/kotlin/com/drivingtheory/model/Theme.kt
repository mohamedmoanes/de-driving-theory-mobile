package com.drivingtheory.model

import com.drivingtheory.platform.StringResolver

data class Theme(
    val id: String,
    val nameKey: String,
    val chapters: List<Chapter>,
) {
    fun name(resolver: StringResolver, language: Language): String = resolver.resolve(nameKey, language)
}
