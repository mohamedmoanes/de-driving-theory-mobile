package com.moanes.drivingtheory

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.drivingtheory.generated.generatedLicenseClasses
import com.drivingtheory.model.Language
import com.moanes.drivingtheory.ui.components.PrimaryButton
import com.moanes.drivingtheory.ui.components.ProgressHeader
import com.moanes.drivingtheory.ui.components.SelectionCard
import com.moanes.drivingtheory.ui.components.SectionCard
import com.moanes.drivingtheory.ui.theme.Dimen
import com.moanes.drivingtheory.ui.theme.DrivingTheoryTheme
import java.util.Locale
import org.koin.androidx.compose.koinViewModel

class IntroActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: IntroViewModel = koinViewModel()
            val state by viewModel.uiState.collectAsState()
            DrivingTheoryTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    if (state.introComplete) {
                        LaunchedEffect(Unit) { startHome(state.licenseClass, state.questionLanguage) }
                    } else {
                        IntroScreen(state, viewModel) { licenseClass, questionLanguage ->
                            startHome(licenseClass, questionLanguage)
                        }
                    }
                }
            }
        }
    }

    private fun startHome(licenseClass: String?, questionLanguage: Language?) {
        val intent = Intent(this, HomeActivity::class.java)
        if (licenseClass != null) {
            intent.putExtra(EXTRA_LICENSE_CLASS, licenseClass)
        }
        if (questionLanguage != null) {
            intent.putExtra(EXTRA_QUESTION_LANGUAGE, questionLanguage.code)
        }
        startActivity(intent)
        finish()
    }
}

private fun languageLabel(language: Language): String {
    val locale = Locale.forLanguageTag(language.code)
    return locale.getDisplayName(locale)
}

private fun languageSubtitle(language: Language): String = when (language) {
    Language.English -> "United Kingdom"
    Language.German -> "Deutschland"
    Language.Arabic -> "Standard"
}

@Composable
private fun IntroScreen(
    state: IntroUiState,
    viewModel: IntroViewModel,
    startHome: (String?, Language?) -> Unit,
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimen.screenPaddingCompact)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            ProgressHeader(
                stepLabel = stringResource(R.string.intro_step_label, state.step + 1, 3),
                percentLabel = stringResource(R.string.intro_percent, (state.progress * 100).toInt()),
                progress = state.progress,
                onBack = { viewModel.previousStep() },
            )

            when (state.step) {
                0 -> LanguageStep(state, viewModel)
                1 -> LicenseStep(state, viewModel)
                2 -> PillarsStep(state, startHome)
            }
        }
    }
}

@Composable
private fun LanguageStep(state: IntroUiState, viewModel: IntroViewModel) {
    Kicker(stringResource(R.string.intro_language_kicker))
    Headline(
        title = stringResource(R.string.intro_language_title),
        body = stringResource(R.string.intro_language_body),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.intro_app_language),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(R.string.intro_default_english),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Language.entries.chunked(2).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        ) {
            row.forEach { language ->
                SelectionCard(
                    title = languageLabel(language),
                    subtitle = languageSubtitle(language),
                    selected = language == state.appLanguage,
                    onClick = { viewModel.selectAppLanguage(language) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    SectionCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.intro_match_exam),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(R.string.intro_match_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = state.matchExam,
                onCheckedChange = { viewModel.setMatchExam(it) },
            )
        }
    }

    if (!state.matchExam) {
        Text(
            stringResource(R.string.intro_question_language),
            style = MaterialTheme.typography.titleMedium,
        )
        Language.entries.forEach { language ->
            SelectionCard(
                title = languageLabel(language),
                subtitle = languageSubtitle(language),
                selected = language == state.questionLanguage,
                onClick = { viewModel.selectQuestionLanguage(language) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    InfoCard(stringResource(R.string.intro_info))
    PrimaryButton(stringResource(R.string.intro_continue), viewModel::nextStep)
    Spacer(Modifier.height(Dimen.spaceS))
}

@Composable
private fun LicenseStep(state: IntroUiState, viewModel: IntroViewModel) {
    Kicker(stringResource(R.string.intro_license_kicker))
    Headline(
        title = stringResource(R.string.intro_license_title),
        body = stringResource(R.string.intro_license_body),
    )

    generatedLicenseClasses.forEach { licenseClass ->
        SelectionCard(
            title = stringResource(R.string.intro_class_title, licenseClass),
            subtitle = stringResource(R.string.intro_class_body, licenseClass),
            selected = licenseClass == (state.licenseClass ?: "B"),
            onClick = { viewModel.selectClass(licenseClass) },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    PrimaryButton(
        label = stringResource(R.string.intro_continue),
        onClick = {
            viewModel.confirmClass()
            viewModel.nextStep()
        },
    )
}

@Composable
private fun PillarsStep(
    state: IntroUiState,
    startHome: (String?, Language?) -> Unit,
) {
    Kicker(stringResource(R.string.intro_pillars_kicker))
    Headline(
        title = stringResource(R.string.intro_pillars_title),
        body = stringResource(R.string.intro_pillars_body),
    )

    SectionCard(modifier = Modifier.fillMaxWidth()) {
        Pillar(stringResource(R.string.intro_pillar_1_title), stringResource(R.string.intro_pillar_1_body))
        Pillar(stringResource(R.string.intro_pillar_2_title), stringResource(R.string.intro_pillar_2_body))
        Pillar(stringResource(R.string.intro_pillar_3_title), stringResource(R.string.intro_pillar_3_body))
    }

    PrimaryButton(
        label = stringResource(R.string.intro_start),
        onClick = { startHome(state.licenseClass, state.questionLanguage) },
    )
    Text(
        stringResource(R.string.intro_settings_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Kicker(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.secondary,
    )
}

@Composable
private fun Headline(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun InfoCard(text: String) {
    SectionCard(modifier = Modifier.fillMaxWidth()) {
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Pillar(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
