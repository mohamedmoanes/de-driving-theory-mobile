package com.moanes.drivingtheory

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moanes.drivingtheory.ui.components.AppCard
import com.moanes.drivingtheory.ui.components.AppTopBar
import com.moanes.drivingtheory.ui.components.IconBadge
import com.moanes.drivingtheory.ui.components.StatusPill
import com.moanes.drivingtheory.ui.theme.Dimen
import com.moanes.drivingtheory.ui.theme.DrivingTheoryTheme
import org.koin.androidx.compose.koinViewModel

class StatsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: StatsViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsState()
            val exportText = stringResource(
                R.string.stats_export_body,
                uiState.masteryPercent,
                uiState.answered,
                uiState.total,
                uiState.correctPercent,
            )
            DrivingTheoryTheme {
                StatsScreen(
                    uiState = uiState,
                    onBack = { finish() },
                    onExport = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, exportText)
                        }
                        startActivity(
                            Intent.createChooser(sendIntent, getString(R.string.stats_export)),
                        )
                    },
                    onDrill = {
                        startActivity(
                            QuestionsListActivity.newIntent(
                                this,
                                filter = QuestionsListFilter.NeedsRetry,
                            ),
                        )
                    },
                    onReview = { questionId ->
                        startActivity(QuizActivity.newIntent(this, questionId))
                    },
                )
            }
        }
    }

    companion object {
        fun newIntent(context: Context): Intent = Intent(context, StatsActivity::class.java)
    }
}

@Composable
private fun StatsScreen(
    uiState: StatsUiState,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onDrill: () -> Unit,
    onReview: (String) -> Unit,
) {
    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.stats_title),
                onBack = onBack,
                actions = {
                    IconButton(onClick = onExport) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = stringResource(R.string.stats_export),
                        )
                    }
                },
            )
        },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimen.screenPaddingCompact)
                .widthIn(max = Dimen.contentMaxWidth),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            item { MasteryCard(uiState) }
            item { PrecisionCard(uiState) }
            item { AttemptsCard(uiState) }
            item { ThemeCard(uiState) }
            item { RetriedCard(uiState, onReview) }
            item {
                if (uiState.needsRetryCount > 0) {
                    Button(
                        onClick = onDrill,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                R.string.stats_drill_failed,
                                uiState.needsRetryCount,
                            ),
                        )
                    }
                }
                OutlinedButton(onClick = onExport, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Text(stringResource(R.string.stats_export))
                }
            }
        }
    }
}

@Composable
private fun MasteryCard(uiState: StatsUiState) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(
                text = stringResource(R.string.stats_ready),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            MasteryRing(uiState.masteryPercent)
        }
        Text(
            stringResource(R.string.stats_mastery_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(
                R.string.stats_mastery_subtitle,
                uiState.mastered,
                uiState.total,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        ) {
            StatMetric(
                icon = Icons.Default.CheckCircle,
                label = stringResource(R.string.stats_attempts),
                value = stringResource(R.string.stats_attempts_value, uiState.attempts),
                modifier = Modifier.weight(1f),
            )
            StatMetric(
                icon = Icons.Default.TrendingUp,
                label = stringResource(R.string.stats_velocity),
                value = stringResource(R.string.stats_velocity_value, uiState.velocity),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MasteryRing(percent: Int) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val progress = MaterialTheme.colorScheme.primary
    Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 8.dp.toPx()),
            )
            drawArc(
                color = progress,
                startAngle = -90f,
                sweepAngle = 360f * percent / 100f,
                useCenter = false,
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        Text(
            "$percent%",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun StatMetric(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = Dimen.spaceM,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS),
    ) {
        IconBadge(
            icon = icon,
            size = 32.dp,
            iconSize = 20.dp,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PrecisionCard(uiState: StatsUiState) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.stats_precision),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            StatusPill(text = stringResource(R.string.stats_all_attempts))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
        ) {
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxWidth().weight(uiState.correctPercent.coerceAtLeast(1).toFloat()),
                color = MaterialTheme.colorScheme.primary,
            ) {}
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxWidth().weight(uiState.wrongPercent.coerceAtLeast(1).toFloat()),
                color = MaterialTheme.colorScheme.error,
            ) {}
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        ) {
            PrecisionMetric(
                label = stringResource(R.string.stats_correct, uiState.correctPercent),
                value = uiState.correctAnswers.toString(),
                detail = stringResource(R.string.stats_clean_first_try, uiState.cleanFirstTry),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            PrecisionMetric(
                label = stringResource(R.string.stats_wrong, uiState.wrongPercent),
                value = uiState.wrongAnswers.toString(),
                detail = stringResource(R.string.stats_cleared_retries, uiState.clearedViaRetries),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PrecisionMetric(
    label: String,
    value: String,
    detail: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentPadding = Dimen.spaceM,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AttemptsCard(uiState: StatsUiState) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.stats_attempts_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            StatusPill(text = stringResource(R.string.stats_solved, uiState.solvedCount))
        }
        Text(
            stringResource(R.string.stats_attempts_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        uiState.buckets.forEach { bucket ->
            val color = when (bucket.key) {
                StatsAttemptBucketKey.First -> MaterialTheme.colorScheme.primary
                StatsAttemptBucketKey.Second -> MaterialTheme.colorScheme.secondary
                StatsAttemptBucketKey.Later -> MaterialTheme.colorScheme.tertiary
            }
            Column(verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(bucketLabel(bucket.key), style = MaterialTheme.typography.bodySmall)
                    Text(
                        stringResource(
                            R.string.stats_bucket_value,
                            bucket.count,
                            bucket.percent,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                LinearProgressIndicator(
                    progress = { bucket.percent / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = color,
                )
            }
        }
    }
}

@Composable
private fun bucketLabel(key: StatsAttemptBucketKey): String = when (key) {
    StatsAttemptBucketKey.First -> stringResource(R.string.stats_bucket_first)
    StatsAttemptBucketKey.Second -> stringResource(R.string.stats_bucket_second)
    StatsAttemptBucketKey.Later -> stringResource(R.string.stats_bucket_later)
}

@Composable
private fun ThemeCard(uiState: StatsUiState) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.stats_themes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            StatusPill(
                text = stringResource(R.string.stats_active_modules, uiState.themes.size),
            )
        }
        uiState.themes.forEach { theme ->
            AppCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentPadding = Dimen.spaceM,
                verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimen.spaceM),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconBadge(
                        icon = Icons.Default.School,
                        size = 40.dp,
                        iconSize = 24.dp,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(theme.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.stats_theme_attempts, theme.averageAttempts),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "${theme.masteryPercent}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (theme.masteryPercent < 70) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                        StatusPill(
                            text = masteryLabel(theme.masteryPercent),
                            containerColor = if (theme.masteryPercent < 70) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = if (theme.masteryPercent < 70) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun masteryLabel(percent: Int): String = when {
    percent >= 85 -> stringResource(R.string.stats_mastery_high)
    percent >= 70 -> stringResource(R.string.stats_mastery_good)
    else -> stringResource(R.string.stats_mastery_focus)
}

@Composable
private fun RetriedCard(
    uiState: StatsUiState,
    onReview: (String) -> Unit,
) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.stats_retried),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            StatusPill(
                text = stringResource(R.string.stats_toughest),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        Text(
            stringResource(R.string.stats_retried_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        uiState.mostRetried.forEach { row ->
            AppCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentPadding = Dimen.spaceM,
                verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        text = stringResource(R.string.stats_question_ref, row.id.takeLast(3)),
                    )
                    StatusPill(
                        text = stringResource(R.string.stats_solved_at, row.solvedAt),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Text(
                    row.title.truncate(58),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(
                        R.string.stats_retry_detail,
                        row.attemptCount,
                        row.failedCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimen.spaceXS)) {
                        row.dots.take(6).forEach { wrong ->
                            Icon(
                                imageVector = if (wrong) Icons.Default.Close else Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (wrong) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                        }
                    }
                    androidx.compose.material3.TextButton(onClick = { onReview(row.id) }) {
                        Text(stringResource(R.string.stats_review))
                    }
                }
            }
        }
    }
}

private fun String.truncate(max: Int): String =
    if (length <= max) this else take(max - 1) + "…"
