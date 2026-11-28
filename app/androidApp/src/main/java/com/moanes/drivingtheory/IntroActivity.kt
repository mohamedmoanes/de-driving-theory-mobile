package com.moanes.drivingtheory

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.drivingtheory.generated.generatedLicenseClasses
import com.drivingtheory.model.Language
import com.drivingtheory.platform.AndroidSettingsStore
import com.drivingtheory.repository.SettingsStore
import java.util.Locale

class IntroActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = AndroidSettingsStore(this)
        if (settings.isIntroComplete()) {
            startHome()
            return
        }

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    IntroScreen(settings, ::startHome)
                }
            }
        }
    }

    private fun startHome() {
        startActivity(Intent(this, HomeActivity::class.java))
        finish()
    }
}

private val walkthrough = listOf(
    R.string.walkthrough_1_title to R.string.walkthrough_1_body,
    R.string.walkthrough_2_title to R.string.walkthrough_2_body,
    R.string.walkthrough_3_title to R.string.walkthrough_3_body,
    R.string.walkthrough_4_title to R.string.walkthrough_4_body,
    R.string.walkthrough_5_title to R.string.walkthrough_5_body,
)

private fun appLanguage(): Language {
    val code = AppCompatDelegate.getApplicationLocales().get(0)?.language
        ?: Locale.getDefault().language
    return Language.entries.firstOrNull { it.code == code.lowercase(Locale.ROOT) } ?: Language.English
}

private fun languageLabel(language: Language): String {
    val locale = Locale.forLanguageTag(language.code)
    return locale.getDisplayName(locale)
}

@Composable
private fun IntroScreen(store: SettingsStore, startHome: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var page by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (step) {
            0 -> ChoiceList(
                title = stringResource(R.string.app_language_title),
                options = Language.entries.map { it.code to languageLabel(it) },
                selected = appLanguage().code,
            ) { code ->
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))
                step = 1
            }

            1 -> ChoiceList(
                title = stringResource(R.string.question_language_title),
                options = Language.entries.map { it.code to languageLabel(it) },
                selected = appLanguage().code,
            ) { code ->
                store.setQuestionLanguage(Language.fromCode(code))
                step = 2
            }

            2 -> ChoiceList(
                title = stringResource(R.string.class_title),
                options = generatedLicenseClasses.map { it to it },
                selected = store.licenseClass(),
            ) { code ->
                store.setLicenseClass(code)
                step = 3
            }

            3 -> {
                val (titleRes, bodyRes) = walkthrough[page]
                Text(stringResource(titleRes), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(bodyRes))
                Button(
                    onClick = {
                        if (page == walkthrough.lastIndex) {
                            startHome()
                        } else {
                            page++
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(
                            if (page == walkthrough.lastIndex) R.string.start else R.string.next,
                        ),
                    )
                }
                Button(onClick = {
                    if (page > 0) page-- else step = 2
                }) {
                    Text(stringResource(R.string.back))
                }
            }
        }

        if (step in 1..2) {
            Button(onClick = { step-- }) {
                Text(stringResource(R.string.back))
            }
        }
    }
}

@Composable
private fun ChoiceList(
    title: String,
    options: List<Pair<String, String>>,
    selected: String?,
    onSelect: (String) -> Unit,
) {
    Text(title, style = MaterialTheme.typography.headlineMedium)
    options.forEach { (value, label) ->
        Button(
            onClick = { onSelect(value) },
            modifier = Modifier.fillMaxWidth(),
            colors = if (value == selected) {
                ButtonDefaults.buttonColors()
            } else {
                ButtonDefaults.outlinedButtonColors()
            },
        ) {
            Text(label)
        }
    }
}
