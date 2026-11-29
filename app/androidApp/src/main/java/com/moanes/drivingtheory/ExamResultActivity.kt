package com.moanes.drivingtheory

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.moanes.drivingtheory.ui.components.AppCard
import com.moanes.drivingtheory.ui.components.AppTopBar
import com.moanes.drivingtheory.ui.components.StatusPill
import com.moanes.drivingtheory.ui.theme.Dimen
import com.moanes.drivingtheory.ui.theme.DrivingTheoryTheme
import org.koin.androidx.compose.koinViewModel

const val EXTRA_EXAM_ATTEMPT_ID = "exam_attempt_id"

class ExamResultActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: ExamResultViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsState()
            DrivingTheoryTheme {
                ExamResultScreen(
                    uiState = uiState,
                    onBack = { finish() },
                    onRetryWrong = {
                        startActivity(
                            ExamActivity.newIntent(
                                this,
                                uiState.reviewRows.map { it.id },
                            ),
                        )
                    },
                    onNewExam = { startActivity(ExamActivity.newIntent(this)) },
                    onDashboard = { finish() },
                )
            }
        }
    }

    companion object {
        fun newIntent(context: Context, attemptId: String): Intent =
            Intent(context, ExamResultActivity::class.java).putExtra(EXTRA_EXAM_ATTEMPT_ID, attemptId)
    }
}

@Composable
private fun ExamResultScreen(
    uiState: ExamResultUiState,
    onBack: () -> Unit,
    onRetryWrong: () -> Unit,
    onNewExam: () -> Unit,
    onDashboard: () -> Unit,
) {
    Scaffold(
        topBar = { AppTopBar(stringResource(R.string.exam_result_title), onBack) },
    ) { padding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        val attempt = uiState.attempt
        if (attempt == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.exam_result_missing))
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimen.screenPaddingCompact)
                .widthIn(max = Dimen.contentMaxWidth),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            item { ResultHero(uiState) }
            item { ResultStats(uiState) }
            item {
                Text(
                    stringResource(R.string.exam_review_missed, uiState.missedCount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(uiState.reviewRows) { row -> ReviewCard(row) }
            item {
                if (uiState.missedCount > 0) {
                    Button(
                        onClick = onRetryWrong,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                R.string.exam_retry_wrong,
                                uiState.missedCount,
                            ),
                        )
                    }
                }
                OutlinedButton(onClick = onNewExam, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.exam_new))
                }
                OutlinedButton(onClick = onDashboard, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.exam_dashboard))
                }
            }
        }
    }
}

@Composable
private fun ResultHero(uiState: ExamResultUiState) {
    val container = if (uiState.passed) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }
    val onContainer = if (uiState.passed) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onError
    }
    AppCard(
        containerColor = container,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
    ) {
        StatusPill(
            text = stringResource(R.string.exam_official_simulation),
            containerColor = onContainer.copy(alpha = 0.2f),
            contentColor = onContainer,
        )
        Text(
            stringResource(
                if (uiState.passed) R.string.exam_passed else R.string.exam_failed,
            ),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = onContainer,
        )
        Text(
            stringResource(
                if (uiState.passed) R.string.exam_passed_body else R.string.exam_failed_body,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = onContainer,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        ) {
            ResultStat(
                label = stringResource(R.string.exam_score_pass_mark),
                value = stringResource(
                    R.string.exam_score_value,
                    uiState.correctCount,
                    uiState.correctCount + uiState.missedCount + uiState.skippedCount,
                    uiState.scorePercent,
                ),
                modifier = Modifier.weight(1f),
                containerColor = onContainer.copy(alpha = 0.1f),
                contentColor = onContainer,
            )
            ResultStat(
                label = stringResource(R.string.exam_fault_points),
                value = stringResource(
                    R.string.exam_fault_points_value,
                    uiState.faultPoints,
                    uiState.maxFaultPoints,
                ),
                modifier = Modifier.weight(1f),
                containerColor = onContainer.copy(alpha = 0.1f),
                contentColor = onContainer,
            )
        }
    }
}

@Composable
private fun ResultStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    containerColor: Color,
    contentColor: Color,
) {
    AppCard(
        modifier = modifier,
        containerColor = containerColor,
        contentPadding = Dimen.spaceM,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = contentColor)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = contentColor)
    }
}

@Composable
private fun ResultStats(uiState: ExamResultUiState) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Stat(value = uiState.correctCount, label = stringResource(R.string.exam_correct))
            Stat(value = uiState.missedCount, label = stringResource(R.string.exam_mistakes), error = true)
            Stat(value = uiState.skippedCount, label = stringResource(R.string.exam_skipped))
        }
        Text(
            stringResource(R.string.exam_readiness, uiState.scorePercent),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Stat(value: Int, label: String, error: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value.toString(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ReviewCard(row: ExamReviewRow) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
    ) {
        StatusPill(
            text = stringResource(R.string.exam_review_number, row.number),
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        )
        Text(row.themeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(row.questionText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        row.imageUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
            )
        }
        AnswerRow(
            icon = Icons.Default.Close,
            label = stringResource(R.string.exam_your_answer),
            value = row.yourAnswer,
            correct = false,
        )
        AnswerRow(
            icon = Icons.Default.CheckCircle,
            label = stringResource(R.string.exam_correct_answer),
            value = row.correctAnswer,
            correct = true,
        )
        Text(
            stringResource(R.string.exam_explanation, row.explanation),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AnswerRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    correct: Boolean,
) {
    val color = if (correct) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = color)
        }
    }
}
