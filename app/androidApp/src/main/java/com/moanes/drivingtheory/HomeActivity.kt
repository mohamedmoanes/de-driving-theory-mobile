package com.moanes.drivingtheory

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.drivingtheory.usecase.ProgressSummary
import com.moanes.drivingtheory.ui.components.AppCard
import com.moanes.drivingtheory.ui.components.IconBadge
import com.moanes.drivingtheory.ui.components.SectionCard
import com.moanes.drivingtheory.ui.components.StatusPill
import com.moanes.drivingtheory.ui.theme.Dimen
import com.moanes.drivingtheory.ui.theme.DrivingTheoryTheme
import org.koin.androidx.compose.koinViewModel

class HomeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: HomeViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsState()
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, viewModel) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) viewModel.loadSummary()
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            DrivingTheoryTheme {
                HomeScreen(
                    uiState = uiState,
                    onRefresh = viewModel::loadSummary,
                    onSettings = { startActivity(SettingsActivity.newIntent(this)) },
                    onDestination = { destination ->
                        when (destination) {
                            HomeDestination.AllQuestions ->
                                startActivity(QuestionsListActivity.newIntent(this))
                            HomeDestination.Themes ->
                                startActivity(BrowseActivity.newIntent(this, BrowseMode.Themes))
                            HomeDestination.Chapters ->
                                startActivity(BrowseActivity.newIntent(this, BrowseMode.Chapters))
                            HomeDestination.Mistakes -> startActivity(
                                QuestionsListActivity.newIntent(
                                    context = this,
                                    filter = QuestionsListFilter.NeedsRetry,
                                ),
                            )
                            is HomeDestination.Resume ->
                                startActivity(QuizActivity.newIntent(this, destination.questionId))
                            HomeDestination.Exam ->
                                startActivity(ExamActivity.newIntent(this))
                            HomeDestination.Stats ->
                                startActivity(StatsActivity.newIntent(this))
                            HomeDestination.KnowledgeBase -> viewModel.showKnowledgePlaceholder()
                        }
                    },
                )
            }
        }
    }

    companion object {
        fun newIntent(context: Context): Intent = Intent(context, HomeActivity::class.java)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    uiState: HomeUiState,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
    onDestination: (HomeDestination) -> Unit,
) {
    Scaffold(
        topBar = { HomeTopBar(uiState.licenseClass, onSettings) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimen.screenPaddingCompact)
                .widthIn(max = Dimen.contentMaxWidth),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            item { GreetingCard(uiState.licenseClass) }
            uiState.summary?.let { summary ->
                item { ReadinessCard(summary) }
            }
            uiState.resume?.let { resume ->
                item { ResumeCard(resume, onDestination) }
            }
            uiState.summary?.let { summary ->
                if (summary.needsRetry > 0) {
                    item { AttentionCard(summary.needsRetry, onDestination) }
                }
            }
            item {
                StudyModules(
                    uiState = uiState,
                    onDestination = onDestination,
                )
            }
            item { HazardTipCard() }
            if (uiState.showKnowledgePlaceholder) {
                item {
                    SectionCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(
                                R.string.home_placeholder,
                                stringResource(R.string.home_knowledge_base),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(
    licenseClass: String?,
    onSettings: () -> Unit,
) {
    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
            ) {
                IconBadge(
                    icon = Icons.Default.DirectionsCar,
                    size = 32.dp,
                    iconSize = 20.dp,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Column {
                    Text(
                        stringResource(R.string.home_brand),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        stringResource(R.string.home_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        actions = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
            ) {
                if (licenseClass != null) {
                    StatusPill(
                        text = stringResource(R.string.home_class_chip, licenseClass),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        icon = Icons.Default.DirectionsCar,
                        iconTint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconBadge(
                    icon = Icons.Default.Person,
                    contentDescription = stringResource(R.string.home_settings),
                    modifier = Modifier.clickable(onClick = onSettings),
                    size = 36.dp,
                    iconSize = 24.dp,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        },
    )
}

@Composable
private fun GreetingCard(licenseClass: String?) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentPadding = Dimen.cardPaddingLarge,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
    ) {
        Text(
            stringResource(R.string.home_greeting_label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            stringResource(R.string.home_greeting_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        if (licenseClass != null) {
            StatusPill(
                text = stringResource(R.string.home_class_chip, licenseClass),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = Icons.Default.DirectionsCar,
                iconSize = 16.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun ReadinessCard(summary: ProgressSummary) {
    val readiness = if (summary.total == 0) {
        0
    } else {
        summary.mastered * 100 / summary.total
    }
    val accuracy = if (summary.answered == 0) {
        0
    } else {
        summary.mastered * 100 / summary.answered
    }
    val confidenceRes = when {
        readiness >= 70 -> R.string.home_confidence_high
        readiness >= 40 -> R.string.home_confidence_building
        else -> R.string.home_confidence_low
    }
    AppCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = Dimen.cardPaddingLarge,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
    ) {
        Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
                ) {
                    Surface(
                        modifier = Modifier.size(10.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {}
                    Text(
                        stringResource(R.string.home_readiness_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                StatusPill(text = stringResource(confidenceRes))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimen.spaceM),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReadinessRing(readiness)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
                ) {
                    Text(
                        stringResource(R.string.home_coverage),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.home_progress_answered, summary.answered, summary.total),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    LinearProgressIndicator(
                        progress = {
                            if (summary.total == 0) 0f else summary.answered / summary.total.toFloat()
                        },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                    )
                    MetricRow(
                        label = stringResource(R.string.home_pass_accuracy),
                        value = "$accuracy%",
                    )
                }
            }
    }
}

@Composable
private fun ReadinessRing(percent: Int) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val progressColor = MaterialTheme.colorScheme.primary
    Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 10.dp.toPx()),
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * percent / 100f,
                useCenter = false,
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "$percent%",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(R.string.home_readiness),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ResumeCard(
    resume: HomeResume,
    onDestination: (HomeDestination) -> Unit,
) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = Dimen.cardPaddingLarge,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceM),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(
                icon = Icons.Default.PlayArrow,
                size = 40.dp,
                iconSize = 24.dp,
                shape = RoundedCornerShape(Dimen.cornerLarge),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
                Column {
                    Text(
                        stringResource(R.string.home_in_progress),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        resume.chapterName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                stringResource(
                    R.string.home_progress_answered,
                    resume.questionNumber,
                    resume.questionTotal,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { resume.percent / 100f },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = MaterialTheme.colorScheme.secondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
                Button(
                    onClick = { onDestination(HomeDestination.Resume(resume.questionId)) },
                    modifier = Modifier.weight(1f).heightIn(min = Dimen.buttonMinHeight),
                    shape = MaterialTheme.shapes.extraLarge,
                ) {
                    Text(stringResource(R.string.home_resume_now))
                    Icon(
                        Icons.Default.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                OutlinedButton(
                    onClick = { onDestination(HomeDestination.Chapters) },
                    modifier = Modifier.heightIn(min = Dimen.buttonMinHeight),
                    shape = MaterialTheme.shapes.extraLarge,
                ) {
                    Icon(
                        Icons.Default.List,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(stringResource(R.string.home_browse_chapters))
                }
            }
    }
}

@Composable
private fun AttentionCard(
    count: Int,
    onDestination: (HomeDestination) -> Unit,
) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentPadding = Dimen.cardPaddingLarge,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        ) {
            IconBadge(
                icon = Icons.Default.Warning,
                size = 36.dp,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            )
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.home_attention_required),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    StatusPill(
                        text = stringResource(R.string.home_high_error_rate),
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                stringResource(R.string.home_attention_message, count),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                stringResource(R.string.home_attention_detail),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Button(
                onClick = { onDestination(HomeDestination.Mistakes) },
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.home_practice_mistakes))
            }
    }
}

@Composable
private fun StudyModules(
    uiState: HomeUiState,
    onDestination: (HomeDestination) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.home_study_modules),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            uiState.licenseClass?.let { licenseClass ->
                Text(
                    stringResource(R.string.home_syllabus, licenseClass),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val summary = uiState.summary
        Row(horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
            ModuleCard(
                title = stringResource(R.string.home_all_questions),
                subtitle = stringResource(R.string.home_module_bank, summary?.total ?: 0),
                footerStart = stringResource(R.string.home_zone_mastered, summary?.mastered ?: 0),
                footerEnd = stringResource(R.string.home_zone_needs_retry, summary?.needsRetry ?: 0),
                icon = Icons.Default.Help,
                modifier = Modifier.weight(1f),
                onClick = { onDestination(HomeDestination.AllQuestions) },
            )
            ModuleCard(
                title = stringResource(R.string.home_by_theme),
                subtitle = stringResource(R.string.home_module_themes, uiState.themeCount),
                footerStart = stringResource(R.string.home_module_chapters, uiState.chapterCount),
                icon = Icons.Default.FolderOpen,
                modifier = Modifier.weight(1f),
                onClick = { onDestination(HomeDestination.Themes) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
            ModuleCard(
                title = stringResource(R.string.home_by_chapter),
                subtitle = stringResource(R.string.home_module_chapters, uiState.chapterCount),
                footerStart = stringResource(R.string.home_module_search),
                icon = Icons.Default.List,
                modifier = Modifier.weight(1f),
                onClick = { onDestination(HomeDestination.Chapters) },
            )
            ModuleCard(
                title = stringResource(R.string.home_knowledge_base),
                subtitle = stringResource(R.string.home_module_knowledge_subtitle),
                footerStart = stringResource(R.string.home_module_search),
                icon = Icons.Default.LibraryBooks,
                modifier = Modifier.weight(1f),
                onClick = { onDestination(HomeDestination.KnowledgeBase) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
            ModuleCard(
                title = stringResource(R.string.home_module_exam),
                subtitle = stringResource(R.string.home_module_exam_subtitle),
                footerStart = stringResource(R.string.exam_question_count_short),
                icon = Icons.Default.Timer,
                accent = true,
                modifier = Modifier.weight(1f),
                onClick = { onDestination(HomeDestination.Exam) },
            )
            ModuleCard(
                title = stringResource(R.string.home_module_stats),
                subtitle = stringResource(R.string.home_module_stats_subtitle),
                footerStart = stringResource(R.string.stats_mastery_title),
                icon = Icons.Default.ShowChart,
                modifier = Modifier.weight(1f),
                onClick = { onDestination(HomeDestination.Stats) },
            )
        }
    }
}

@Composable
private fun ModuleCard(
    title: String,
    subtitle: String,
    footerStart: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    footerEnd: String? = null,
    accent: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val containerColor = if (accent) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val contentColor = if (accent) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    AppCard(
        modifier = modifier
            .heightIn(min = 132.dp)
            .clickable(enabled = enabled, onClick = onClick),
        containerColor = containerColor,
        contentPadding = Dimen.cardPadding,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
    ) {
        IconBadge(
            icon = icon,
            size = 36.dp,
            iconSize = 20.dp,
            containerColor = if (accent) {
                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            contentColor = if (accent) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.primary
            },
        )
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = contentColor)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (accent) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Spacer(modifier = Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    footerStart,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (accent) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
                if (footerEnd != null) {
                    Text(
                        footerEnd,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = contentColor,
                )
            }
    }
}

@Composable
private fun HazardTipCard() {
    AppCard(
        containerColor = MaterialTheme.colorScheme.primary,
        contentPadding = Dimen.cardPaddingLarge,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS),
    ) {
        Text(
            stringResource(R.string.home_hazard_tip_label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondaryContainer,
        )
        Text(
            stringResource(R.string.home_hazard_tip),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
