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
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.drivingtheory.usecase.ProgressSummary
import com.moanes.drivingtheory.ui.components.SectionCard
import com.moanes.drivingtheory.ui.theme.Dimen
import com.moanes.drivingtheory.ui.theme.DrivingTheoryTheme
import org.koin.androidx.compose.koinViewModel

data class HomeLaunch(
    val key: String,
    val questionId: String? = null,
)

class HomeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: HomeViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsState()
            DrivingTheoryTheme {
                HomeScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onSettings = { startActivity(SettingsActivity.newIntent(this)) },
                    onLaunch = { launch ->
                        val intent = when (launch.key) {
                            "all" -> QuestionsListActivity.newIntent(this)
                            "theme" -> BrowseActivity.newIntent(this, BrowseMode.Themes)
                            "chapter" -> BrowseActivity.newIntent(this, BrowseMode.Chapters)
                            "resume" -> {
                                val questionId = launch.questionId ?: return@HomeScreen
                                QuizActivity.newIntent(this, questionId)
                            }
                            "mistakes" -> QuestionsListActivity.newIntent(
                                context = this,
                                filter = QuestionsListFilter.NeedsRetry,
                            )
                            else -> return@HomeScreen
                        }
                        startActivity(intent)
                    },
                )
            }
        }
    }

    companion object {
        fun newIntent(context: Context): Intent = Intent(context, HomeActivity::class.java)
    }
}

@Composable
private fun HomeScreen(
    uiState: HomeUiState,
    viewModel: HomeViewModel,
    onSettings: () -> Unit,
    onLaunch: (HomeLaunch) -> Unit,
) {
    Scaffold(
        topBar = { HomeTopBar(uiState.licenseClass, onSettings) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimen.screenPaddingCompact)
                .widthIn(max = Dimen.contentMaxWidth),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            if (uiState.isLoading && uiState.summary == null) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }
            item { GreetingCard(uiState.licenseClass) }
            uiState.summary?.let { summary ->
                item { ReadinessCard(summary) }
            }
            uiState.resume?.let { resume ->
                item { ResumeCard(resume, onLaunch) }
            }
            uiState.summary?.let { summary ->
                if (summary.needsRetry > 0) {
                    item { AttentionCard(summary.needsRetry, onLaunch) }
                }
            }
            item {
                StudyModules(
                    uiState = uiState,
                    onLaunch = onLaunch,
                    onPlaceholder = viewModel::selectDestination,
                )
            }
            item { HazardTipCard() }
            uiState.selectedDestination?.let { key ->
                item {
                    SectionCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(R.string.home_placeholder, stringResource(placeholderLabel(key))),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

private fun placeholderLabel(key: String): Int = when (key) {
    "knowledge" -> R.string.home_knowledge_base
    "settings" -> R.string.home_settings
    else -> R.string.home_exams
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
                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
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
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Default.DirectionsCar,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                stringResource(R.string.home_class_chip, licenseClass),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
                Surface(
                    modifier = Modifier.size(36.dp).clickable(onClick = onSettings),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = stringResource(R.string.home_settings),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun GreetingCard(licenseClass: String?) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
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
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Default.DirectionsCar,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                        Text(
                            stringResource(R.string.home_class_chip, licenseClass),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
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
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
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
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        stringResource(confidenceRes),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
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
    onLaunch: (HomeLaunch) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimen.spaceM),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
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
                    onClick = { onLaunch(HomeLaunch("resume", resume.questionId)) },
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
                    onClick = { onLaunch(HomeLaunch("chapter")) },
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
}

@Composable
private fun AttentionCard(
    count: Int,
    onLaunch: (HomeLaunch) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
            ) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onError,
                        )
                    }
                }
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
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.error,
                    ) {
                        Text(
                            stringResource(R.string.home_high_error_rate),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onError,
                        )
                    }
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
                onClick = { onLaunch(HomeLaunch("mistakes")) },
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
}

@Composable
private fun StudyModules(
    uiState: HomeUiState,
    onLaunch: (HomeLaunch) -> Unit,
    onPlaceholder: (String) -> Unit,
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
                onClick = { onLaunch(HomeLaunch("all")) },
            )
            ModuleCard(
                title = stringResource(R.string.home_by_theme),
                subtitle = stringResource(R.string.home_module_themes, uiState.themeCount),
                footerStart = stringResource(R.string.home_module_chapters, uiState.chapterCount),
                icon = Icons.Default.FolderOpen,
                modifier = Modifier.weight(1f),
                onClick = { onLaunch(HomeLaunch("theme")) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
            ModuleCard(
                title = stringResource(R.string.home_by_chapter),
                subtitle = stringResource(R.string.home_module_chapters, uiState.chapterCount),
                footerStart = stringResource(R.string.home_module_search),
                icon = Icons.Default.List,
                modifier = Modifier.weight(1f),
                onClick = { onLaunch(HomeLaunch("chapter")) },
            )
            ModuleCard(
                title = stringResource(R.string.home_knowledge_base),
                subtitle = stringResource(R.string.home_module_knowledge_subtitle),
                footerStart = stringResource(R.string.home_module_search),
                icon = Icons.Default.LibraryBooks,
                modifier = Modifier.weight(1f),
                onClick = { onPlaceholder("knowledge") },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
            ModuleCard(
                title = stringResource(R.string.home_module_exam),
                subtitle = stringResource(R.string.home_module_exam_subtitle),
                footerStart = stringResource(R.string.home_module_exam_subtitle),
                icon = Icons.Default.Timer,
                accent = true,
                enabled = false,
                modifier = Modifier.weight(1f),
                onClick = {},
            )
            Spacer(modifier = Modifier.weight(1f))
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
    Surface(
        modifier = modifier
            .heightIn(min = 132.dp)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = containerColor,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (accent) {
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = if (accent) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
            }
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
}

@Composable
private fun HazardTipCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
        ),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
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
}
