package com.drivingtheory.model

enum class Language(val code: String, val suffix: String) {
    English("en", ""),
    German("de", "_de"),
    Arabic("ar", "_ar");

    companion object {
        fun fromCode(code: String): Language = entries.firstOrNull { it.code == code }
            ?: error("Unknown language code: $code")
    }
}
