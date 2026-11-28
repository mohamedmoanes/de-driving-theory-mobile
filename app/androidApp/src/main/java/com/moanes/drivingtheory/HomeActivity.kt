package com.moanes.drivingtheory

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.drivingtheory.usecase.ProgressSummary
import com.moanes.drivingtheory.ui.components.AppTopBar
import com.moanes.drivingtheory.ui.components.SectionCard
import com.moanes.drivingtheory.ui.theme.Dimen
import com.moanes.drivingtheory.ui.theme.DrivingTheoryTheme
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

const val EXTRA_LICENSE_CLASS = "license_class"

class HomeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val licenseClass = intent.getStringExtra(EXTRA_LICENSE_CLASS) ?: "B"
        val questionLanguageCode = intent.getStringExtra(EXTRA_QUESTION_LANGUAGE) ?: "en"

        setContent {
            val viewModel: HomeViewModel = koinViewModel(
                parameters = { parametersOf(licenseClass) },
            )
            val uiState by viewModel.uiState.collectAsState()
            DrivingTheoryTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    HomeScreen(uiState, viewModel) {
                        startActivity(
                            Intent(this, QuizActivity::class.java).apply {
                                putExtra(EXTRA_LICENSE_CLASS, licenseClass)
                                putExtra(EXTRA_QUESTION_LANGUAGE, questionLanguageCode)
                            },
                        )
                    }
                }
            }
        }
    }
}

private data class HomeDestination(
    val labelRes: Int,
    val key: String,
    val enabled: Boolean = true,
)

private val homeDestinations = listOf(
    HomeDestination(R.string.home_all_questions, "all"),
    HomeDestination(R.string.home_by_theme, "theme"),
    HomeDestination(R.string.home_by_chapter, "chapter"),
    HomeDestination(R.string.home_exams, "exams", enabled = false),
    HomeDestination(R.string.home_knowledge_base, "knowledge"),
    HomeDestination(R.string.home_settings, "settings"),
)

@Composable
private fun HomeScreen(
    uiState: HomeUiState,
    viewModel: HomeViewModel,
    onLaunchQuiz: () -> Unit,
) {
    Scaffold(
        topBar = {
            AppTopBar(stringResource(R.string.home_title))
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimen.screenPaddingCompact)
                .widthIn(max = Dimen.contentMaxWidth),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ProgressCard(uiState.summary, uiState.isLoading)
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
            ) {
                items(homeDestinations) { destination ->
                    Button(
                        onClick = {
                            if (destination.key == "all") {
                                onLaunchQuiz()
                            } else {
                                viewModel.selectDestination(destination.key)
                            }
                        },
                        enabled = destination.enabled,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(destination.labelRes))
                    }
                }
            }
            uiState.selectedDestination?.let { key ->
                val labelRes = homeDestinations.first { it.key == key }.labelRes
                SectionCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.home_placeholder, stringResource(labelRes)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressCard(summary: ProgressSummary?, isLoading: Boolean) {
    SectionCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        ) {
            Text(
                stringResource(R.string.home_progress_title),
                style = MaterialTheme.typography.titleMedium,
            )
            if (summary == null) {
                if (isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            } else {
                val fraction = if (summary.total == 0) 0f else summary.answered / summary.total.toFloat()
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(R.string.home_progress_answered, summary.answered, summary.total),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    stringResource(R.string.home_zone_mastered, summary.mastered),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    stringResource(R.string.home_zone_needs_retry, summary.needsRetry),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    stringResource(R.string.home_zone_never_correct, summary.neverCorrect),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    stringResource(R.string.home_zone_unseen, summary.unseen),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
