package com.drivingtheory.repository

import com.drivingtheory.model.Language

interface SettingsStore {
    fun questionLanguage(): Language?
    fun setQuestionLanguage(language: Language)
    fun licenseClass(): String?
    fun setLicenseClass(licenseClass: String)

    fun isIntroComplete(): Boolean = questionLanguage() != null && licenseClass() != null
}
