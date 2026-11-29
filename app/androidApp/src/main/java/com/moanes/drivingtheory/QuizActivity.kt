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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.drivingtheory.model.AnswerType
import com.moanes.drivingtheory.ui.components.AppTopBar
import com.moanes.drivingtheory.ui.components.ChoiceButton
import com.moanes.drivingtheory.ui.components.SectionCard
import com.moanes.drivingtheory.ui.theme.Dimen
import com.moanes.drivingtheory.ui.theme.DrivingTheoryTheme
import org.koin.androidx.compose.koinViewModel

const val EXTRA_THEME_ID = "theme_id"
const val EXTRA_CHAPTER_ID = "chapter_id"
const val EXTRA_QUESTION_ID = "question_id"

private const val MAX_VIDEO_VIEWS = 5

class QuizActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: QuizViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsState()
            DrivingTheoryTheme {
                QuizScreen(uiState, viewModel, onBack = { finish() })
            }
        }
    }

    companion object {
        fun newIntent(context: Context, questionId: String): Intent =
            Intent(context, QuizActivity::class.java).putExtra(EXTRA_QUESTION_ID, questionId)
    }
}

@Composable
private fun QuizScreen(
    uiState: QuizUiState,
    viewModel: QuizViewModel,
    onBack: () -> Unit,
) {
    var fullImage by remember { mutableStateOf<String?>(null) }
    var fullVideo by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            AppTopBar(stringResource(R.string.quiz_title), onBack)
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimen.screenPaddingCompact)
                .widthIn(max = Dimen.contentMaxWidth)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            when {
                uiState.isLoading -> QuizLoading()
                uiState.question == null -> QuizEmpty()
                else -> {
                    QuestionContent(
                        uiState = uiState,
                        onImageClick = { fullImage = it },
                        onVideoClick = { fullVideo = it },
                    )
                    AnswerSection(uiState, viewModel)
                    FeedbackSection(uiState, viewModel)
                }
            }
        }
    }

    fullImage?.let { url ->
        FullScreenImage(url) { fullImage = null }
    }
    fullVideo?.let { url ->
        FullScreenVideo(
            url = url,
            onClose = { fullVideo = null },
            onWatched = { viewModel.recordVideoView(url) },
        )
    }
}

@Composable
private fun QuizLoading() {
    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
}

@Composable
private fun QuizEmpty() {
    SectionCard(modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.quiz_empty))
    }
}

@Composable
private fun QuestionContent(
    uiState: QuizUiState,
    onImageClick: (String) -> Unit,
    onVideoClick: (String) -> Unit,
) {
    val question = uiState.question ?: return
    SectionCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.quiz_position, uiState.index + 1, uiState.total),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(uiState.questionText, style = MaterialTheme.typography.headlineSmall)

        question.imageUrls.firstOrNull()?.let { url ->
            ImagePreview(url) { onImageClick(url) }
        }

        question.videoUrls.firstOrNull()?.let { url ->
            val views = uiState.videoViews[url].orZero()
            if (views < MAX_VIDEO_VIEWS) {
                Button(
                    onClick = { onVideoClick(url) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.quiz_video_watch, MAX_VIDEO_VIEWS - views))
                }
            } else {
                Text(
                    stringResource(R.string.quiz_video_limit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (question.imageUrls.isEmpty()) {
                    Text(
                        stringResource(R.string.quiz_video_no_image),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun Int?.orZero(): Int = this ?: 0

@Composable
private fun ImagePreview(url: String, onClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        AsyncImage(
            model = url,
            contentDescription = stringResource(R.string.quiz_image_open),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(180.dp),
        )
    }
}

@Composable
private fun FullScreenImage(url: String, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(onClick = onDismiss),
        ) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Dimen.screenPaddingCompact),
            ) {
                Text(stringResource(R.string.quiz_close))
            }
        }
    }
}

@Composable
private fun FullScreenVideo(url: String, onClose: () -> Unit, onWatched: () -> Unit) {
    val context = LocalContext.current
    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            playWhenReady = true
            addListener(object : Player.Listener {
                var invalidView = false

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (!isPlaying && playbackState != Player.STATE_ENDED && currentPosition > 0) {
                        invalidView = true
                    }
                }

                override fun onPositionDiscontinuity(
                    oldPosition: Player.PositionInfo,
                    newPosition: Player.PositionInfo,
                    reason: Int,
                ) {
                    if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                        invalidView = true
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED && !invalidView) {
                        onWatched()
                    }
                }
            })
            prepare()
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = true
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            Button(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Dimen.screenPaddingCompact),
            ) {
                Text(stringResource(R.string.quiz_close))
            }
        }
    }
}

@Composable
private fun AnswerSection(uiState: QuizUiState, viewModel: QuizViewModel) {
    val question = uiState.question ?: return
    if (question.answerType == AnswerType.Input) {
        InputAnswer(uiState, viewModel)
    } else {
        OptionAnswers(uiState, viewModel)
    }
}

@Composable
private fun InputAnswer(uiState: QuizUiState, viewModel: QuizViewModel) {
    OutlinedTextField(
        value = uiState.inputValue,
        onValueChange = viewModel::setInput,
        label = { Text(stringResource(R.string.quiz_input_label)) },
        enabled = uiState.answerState == QuizAnswerState.Idle,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun OptionAnswers(uiState: QuizUiState, viewModel: QuizViewModel) {
    uiState.options.forEach { option ->
        ChoiceButton(
            label = option.label,
            selected = option.key in uiState.selectedKeys,
            onClick = { viewModel.toggleOption(option.key) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun FeedbackSection(uiState: QuizUiState, viewModel: QuizViewModel) {
    if (uiState.answerState == QuizAnswerState.Idle) {
        Button(
            onClick = viewModel::checkAnswer,
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimen.buttonMinHeight),
        ) {
            Text(stringResource(R.string.quiz_check))
        }
        return
    }

    val correct = uiState.answerState == QuizAnswerState.Correct
    Text(
        stringResource(if (correct) R.string.quiz_correct else R.string.quiz_incorrect),
        color = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.titleMedium,
    )
    Text(
        stringResource(R.string.quiz_explanation, uiState.explanation),
        style = MaterialTheme.typography.bodyMedium,
    )
    Button(
        onClick = viewModel::nextQuestion,
        modifier = Modifier.fillMaxWidth().heightIn(min = Dimen.buttonMinHeight),
    ) {
        Text(stringResource(R.string.quiz_next))
    }
}
