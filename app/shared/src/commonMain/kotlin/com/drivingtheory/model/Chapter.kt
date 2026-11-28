package com.drivingtheory.model

import com.drivingtheory.platform.StringResolver

data class Chapter(
    val id: String,
    val nameKey: String,
    val path: String,
    val questionCount: Int,
    val imageCount: Int,
    val videoCount: Int,
    val checksum: String,
) {
    fun name(resolver: StringResolver, language: Language): String = resolver.resolve(nameKey, language)
}
