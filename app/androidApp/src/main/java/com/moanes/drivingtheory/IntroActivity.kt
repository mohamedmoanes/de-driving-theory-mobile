package com.moanes.drivingtheory

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.drivingtheory.generated.generatedLicenseClasses
import com.drivingtheory.model.Language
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
                        LaunchedEffect(Unit) { startHome(state.licenseClass) }
                    } else {
                        IntroScreen(state, viewModel) { startHome(state.licenseClass) }
                    }
                }
            }
        }
    }

    private fun startHome(licenseClass: String?) {
        val intent = Intent(this, HomeActivity::class.java)
        if (licenseClass != null) {
            intent.putExtra(EXTRA_LICENSE_CLASS, licenseClass)
        }
        startActivity(intent)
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

private fun languageLabel(language: Language): String {
    val locale = Locale.forLanguageTag(language.code)
    return locale.getDisplayName(locale)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
private fun IntroScreen(
    state: IntroUiState,
    viewModel: IntroViewModel,
    startHome: (String?) -> Unit,
) {
    val activity = LocalContext.current as Activity
    val windowSizeClass = calculateWindowSizeClass(activity = activity)
    val twoColumns = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
    val step = state.step
    val page = state.page

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.intro_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(if (twoColumns) Dimen.screenPaddingMedium else Dimen.screenPaddingCompact)
                .animateContentSize(spring()),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.heightIn(min = Dimen.spaceXS))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = Dimen.contentMaxWidth)
                    .weight(1f),
            ) {
                when (step) {
                    0 -> ChoiceList(
                        title = stringResource(R.string.app_language_title),
                        options = Language.entries.map { it.code to languageLabel(it) },
                        selected = state.appLanguage.code,
                        twoColumns = twoColumns,
                    ) { code ->
                        viewModel.selectAppLanguage(Language.fromCode(code))
                    }

                    1 -> ChoiceList(
                        title = stringResource(R.string.question_language_title),
                        options = Language.entries.map { it.code to languageLabel(it) },
                        selected = (state.questionLanguage ?: state.appLanguage).code,
                        twoColumns = twoColumns,
                    ) { code ->
                        viewModel.selectQuestionLanguage(Language.fromCode(code))
                    }

                    2 -> ChoiceList(
                        title = stringResource(R.string.class_title),
                        options = generatedLicenseClasses.map { it to it },
                        selected = state.licenseClass,
                        twoColumns = twoColumns,
                    ) { code ->
                        viewModel.selectClass(code)
                    }

                    3 -> WalkthroughStep(
                        page = page,
                        progress = state.progress,
                        onNext = { viewModel.nextPage() },
                        onBack = { viewModel.previousPage() },
                        onStart = { startHome(state.licenseClass) },
                    )
                }
            }

            if (step in 1..2) {
                TextButton(
                    onClick = { viewModel.previousStep() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.back))
                }
            }
        }
    }
}

@Composable
private fun ChoiceList(
    title: String,
    options: List<Pair<String, String>>,
    selected: String?,
    twoColumns: Boolean,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        options.chunked(if (twoColumns) 2 else 1).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
            ) {
                rowItems.forEach { (value, label) ->
                    ChoiceButton(
                        label = label,
                        selected = value == selected,
                        onClick = { onSelect(value) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoiceButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttonModifier = modifier.heightIn(min = Dimen.buttonMinHeight)
    if (selected) {
        FilledTonalButton(onClick = onClick, modifier = buttonModifier) {
            Text(label)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = buttonModifier) {
            Text(label)
        }
    }
}

@Composable
private fun WalkthroughStep(
    page: Int,
    progress: Float,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onStart: () -> Unit,
) {
    val (titleRes, bodyRes) = walkthrough[page]
    Column(verticalArrangement = Arrangement.spacedBy(Dimen.spaceM)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        ) {
            Column(
                modifier = Modifier.padding(Dimen.cardPadding),
                verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
            ) {
                Text(stringResource(titleRes), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(bodyRes), style = MaterialTheme.typography.bodyLarge)
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = if (page == walkthrough.lastIndex) onStart else onNext,
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimen.buttonMinHeight),
        ) {
            Text(
                stringResource(
                    if (page == walkthrough.lastIndex) R.string.start else R.string.next,
                ),
            )
        }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.back))
        }
    }
}
