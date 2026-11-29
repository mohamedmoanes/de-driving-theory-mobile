package com.moanes.drivingtheory

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.collections.immutable.ImmutableSet
import org.koin.androidx.compose.koinViewModel

class ExamActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: ExamViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsState()
            DrivingTheoryTheme {
                ExamScreen(
                    uiState = uiState,
                    onBack = { finish() },
                    onToggleOption = viewModel::toggleOption,
                    onSetInput = viewModel::setInput,
                    onToggleMark = viewModel::toggleMark,
                    onSaveAndNext = viewModel::saveAndNext,
                    onPrevious = viewModel::previousQuestion,
                    onNext = viewModel::nextQuestion,
                    onGoTo = viewModel::goTo,
                    onToggleReview = viewModel::toggleReview,
                    onSubmit = viewModel::submit,
                )
                LaunchedEffect(Unit) {
                    viewModel.finishEvent.collect {
                        startActivity(ExamResultActivity.newIntent(this@ExamActivity, it))
                        finish()
                    }
                }
            }
        }
    }

    companion object {
        fun newIntent(context: Context, questionIds: List<String> = emptyList()): Intent =
            Intent(context, ExamActivity::class.java)
                .putExtra(EXTRA_EXAM_QUESTION_IDS, questionIds.toTypedArray())
    }
}

const val EXTRA_EXAM_QUESTION_IDS = "exam_question_ids"

@Composable
private fun ExamScreen(
    uiState: ExamUiState,
    onBack: () -> Unit,
    onToggleOption: (String) -> Unit,
    onSetInput: (String) -> Unit,
    onToggleMark: () -> Unit,
    onSaveAndNext: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onGoTo: (Int) -> Unit,
    onToggleReview: () -> Unit,
    onSubmit: () -> Unit,
) {
    Scaffold(
        topBar = {
            ExamTopBar(onBack)
        },
    ) { padding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimen.screenPaddingCompact)
                .widthIn(max = Dimen.contentMaxWidth),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
            ) {
                ExamHeader(uiState)
                QuestionCard(uiState, onToggleOption, onSetInput)
                ExamNavigation(
                    uiState = uiState,
                    onPrevious = onPrevious,
                    onSaveAndNext = onSaveAndNext,
                    onToggleReview = onToggleReview,
                )
            }
            Spacer(Modifier.height(Dimen.spaceS))
            ExamBottomBar(
                uiState = uiState,
                onToggleMark = onToggleMark,
                onPrevious = onPrevious,
                onNext = onNext,
                onSubmit = onSubmit,
            )
        }
        if (uiState.isReviewing) {
            QuestionMapOverlay(
                uiState = uiState,
                onClose = onToggleReview,
                onGoTo = { index ->
                    onGoTo(index)
                    onToggleReview()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExamTopBar(onBack: () -> Unit) {
    AppTopBar(stringResource(R.string.exam_title), onBack)
}

@Composable
private fun ExamHeader(uiState: ExamUiState) {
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
                stringResource(R.string.exam_question_position, uiState.index + 1, uiState.total),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            StatusPill(text = stringResource(R.string.exam_review))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceXS),
        ) {
            repeat(uiState.total) { index ->
                val color = when {
                    index in uiState.answeredIndexes -> MaterialTheme.colorScheme.primary
                    index == uiState.index -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp),
                    color = color,
                    shape = RoundedCornerShape(Dimen.spaceXS),
                ) {}
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        ) {
            Metric(
                label = stringResource(R.string.exam_remaining),
                value = formatTime(uiState.remainingSeconds),
                modifier = Modifier.weight(1f),
            )
            Metric(
                label = stringResource(R.string.exam_fault_points),
                value = stringResource(
                    R.string.exam_fault_points_value,
                    uiState.faultPoints,
                    uiState.maxFaultPoints,
                ),
                modifier = Modifier.weight(1f),
                error = uiState.faultPoints > 0,
            )
        }
    }
}

@Composable
private fun Metric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    error: Boolean = false,
) {
    AppCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = Dimen.spaceM,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun QuestionCard(
    uiState: ExamUiState,
    onToggleOption: (String) -> Unit,
    onSetInput: (String) -> Unit,
) {
    val question = uiState.question ?: return
    AppCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(
                text = uiState.themeLabel,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            if (question.points > 0) {
                StatusPill(
                    text = stringResource(R.string.exam_question_points, question.points),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
        Text(
            uiState.questionText,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        question.imageUrls.firstOrNull()?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(180.dp),
            )
        }
        if (uiState.answerType == com.drivingtheory.model.AnswerType.Input) {
            OutlinedTextField(
                value = uiState.inputValue,
                onValueChange = onSetInput,
                label = { Text(stringResource(R.string.quiz_input_label)) },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            uiState.options.forEach { option ->
                val selected = option.key in uiState.selectedKeys
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleOption(option.key) },
                    shape = RoundedCornerShape(Dimen.cornerXL),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(Dimen.cardPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimen.spaceM),
                    ) {
                        RadioCircle(selected)
                        Text(
                            option.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RadioCircle(selected: Boolean) {
    Surface(
        modifier = Modifier.size(24.dp),
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(
            2.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
    ) {}
}

@Composable
private fun ExamNavigation(
    uiState: ExamUiState,
    onPrevious: () -> Unit,
    onSaveAndNext: () -> Unit,
    onToggleReview: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(onClick = onPrevious, enabled = uiState.index > 0) {
            Icon(Icons.Default.ArrowBack, contentDescription = null)
            Text(stringResource(R.string.exam_previous))
        }
        Button(
            onClick = onSaveAndNext,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                if (uiState.index == uiState.total - 1) {
                    stringResource(R.string.exam_finish)
                } else {
                    stringResource(R.string.exam_next_question)
                },
            )
            Icon(Icons.Default.ArrowForward, contentDescription = null)
        }
        IconButton(onClick = onToggleReview) {
            Icon(Icons.Default.GridOn, contentDescription = stringResource(R.string.exam_question_map))
        }
    }
}

@Composable
private fun ExamBottomBar(
    uiState: ExamUiState,
    onToggleMark: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSubmit: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onToggleMark) {
            Icon(Icons.Default.Bookmark, contentDescription = stringResource(R.string.exam_mark))
        }
        IconButton(onClick = onPrevious, enabled = uiState.index > 0) {
            Icon(Icons.Default.ArrowBack, contentDescription = null)
        }
        IconButton(onClick = onNext, enabled = uiState.index < uiState.total - 1) {
            Icon(Icons.Default.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun QuestionMapOverlay(
    uiState: ExamUiState,
    onClose: () -> Unit,
    onGoTo: (Int) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        AppCard(
            modifier = Modifier
                .padding(Dimen.screenPaddingCompact)
                .widthIn(max = 420.dp)
                .clickable(enabled = false) {},
            containerColor = MaterialTheme.colorScheme.surface,
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.exam_question_map),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = null)
                }
            }
            LazyColumn(
                modifier = Modifier.height(420.dp),
                verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
            ) {
                items(uiState.total) { index ->
                    val answered = index in uiState.answeredIndexes
                    val current = index == uiState.index
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onGoTo(index) },
                        shape = RoundedCornerShape(Dimen.cornerMedium),
                        color = when {
                            current -> MaterialTheme.colorScheme.primaryContainer
                            answered -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(Dimen.spaceM),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringResource(R.string.exam_question_number, index + 1))
                            if (index in uiState.markedIndexes) {
                                Icon(Icons.Default.Flag, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
