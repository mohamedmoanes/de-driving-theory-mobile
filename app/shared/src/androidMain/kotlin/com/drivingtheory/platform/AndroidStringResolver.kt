package com.drivingtheory.platform

import android.content.Context
import android.content.res.Configuration
import com.drivingtheory.model.Language
import java.util.Locale

class AndroidStringResolver(context: Context) : StringResolver {
    private val appContext = context.applicationContext

    override fun resolve(key: String, language: Language): String {
        val configuration = Configuration(appContext.resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(language.code))
        val localized = appContext.createConfigurationContext(configuration).resources
        val identifier = localized.getIdentifier(key, "string", appContext.packageName)
        return if (identifier == 0) key else localized.getString(identifier)
    }
}
