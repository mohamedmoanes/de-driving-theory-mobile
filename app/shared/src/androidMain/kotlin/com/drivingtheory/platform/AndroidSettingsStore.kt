package com.drivingtheory.platform

import android.content.Context
import com.drivingtheory.model.Language
import com.drivingtheory.repository.SettingsStore

class AndroidSettingsStore(context: Context) : SettingsStore {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    override fun questionLanguage(): Language? = preferences.getString(KEY_QUESTION_LANGUAGE, null)?.let { code ->
        runCatching { Language.fromCode(code) }.getOrNull()
    }

    override fun setQuestionLanguage(language: Language) {
        preferences.edit().putString(KEY_QUESTION_LANGUAGE, language.code).apply()
    }

    override fun licenseClass(): String? = preferences.getString(KEY_LICENSE_CLASS, null)

    override fun setLicenseClass(licenseClass: String) {
        preferences.edit().putString(KEY_LICENSE_CLASS, licenseClass).apply()
    }

    private companion object {
        const val PREFERENCES = "driving_theory_settings"
        const val KEY_QUESTION_LANGUAGE = "question_language"
        const val KEY_LICENSE_CLASS = "license_class"
    }
}
