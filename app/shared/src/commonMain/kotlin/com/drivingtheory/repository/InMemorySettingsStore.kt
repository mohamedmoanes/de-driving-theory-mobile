package com.drivingtheory.repository

import com.drivingtheory.model.Language

class InMemorySettingsStore : SettingsStore {
    private var questionLanguage: Language? = null
    private var licenseClass: String? = null

    override fun questionLanguage(): Language? = questionLanguage

    override fun setQuestionLanguage(language: Language) {
        questionLanguage = language
    }

    override fun licenseClass(): String? = licenseClass

    override fun setLicenseClass(licenseClass: String) {
        this.licenseClass = licenseClass
    }
}
