package com.moanes.drivingtheory.ui

import androidx.annotation.StringRes
import com.drivingtheory.model.Language
import com.moanes.drivingtheory.R
import java.util.Locale

fun Language.displayName(): String {
    val locale = Locale.forLanguageTag(code)
    return locale.getDisplayName(locale)
}

@StringRes
fun Language.regionRes(): Int = when (this) {
    Language.English -> R.string.language_region_english
    Language.German -> R.string.language_region_german
    Language.Arabic -> R.string.language_region_arabic
}
