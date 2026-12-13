package com.moanes.drivingtheory

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.moanes.drivingtheory.ui.components.AppCard
import com.moanes.drivingtheory.ui.components.AppTopBar
import com.moanes.drivingtheory.ui.components.FilterChipRow
import com.moanes.drivingtheory.ui.components.FilterOption
import com.moanes.drivingtheory.ui.components.SearchField
import com.moanes.drivingtheory.ui.theme.Dimen
import com.moanes.drivingtheory.ui.theme.DrivingTheoryTheme
import kotlinx.collections.immutable.persistentListOf
import org.koin.androidx.compose.koinViewModel

const val EXTRA_QUESTION_FILTER = "question_filter"

class QuestionsListActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: QuestionsListViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsState()
            DrivingTheoryTheme {
                QuestionsListScreen(
                    uiState = uiState,
                    onBack = { finish() },
                    onSearch = viewModel::setSearch,
                    onFilter = viewModel::setFilter,
                    onMediaFilter = viewModel::setMediaFilter,
                    onPointsFilter = viewModel::setPointsFilter,
                    onSort = viewModel::setSort,
                    onOpenQuestion = { questionId, ids ->
                        startActivity(QuizActivity.newIntent(this, questionId, ids))
                    },
                    onShuffle = { ids ->
                        ids.randomOrNull()?.let { questionId ->
                            startActivity(QuizActivity.newIntent(this, questionId, ids))
                        }
                    },
                )
            }
        }
    }

    companion object {
        fun newIntent(
            context: Context,
            themeId: String? = null,
            chapterId: String? = null,
            filter: QuestionsListFilter? = null,
        ): Intent = Intent(context, QuestionsListActivity::class.java).apply {
            if (themeId != null) {
                putExtra(EXTRA_THEME_ID, themeId)
            }
            if (chapterId != null) {
                putExtra(EXTRA_CHAPTER_ID, chapterId)
            }
            if (filter != null) {
                putExtra(EXTRA_QUESTION_FILTER, filter.name)
            }
        }
    }
}

@Composable
private fun QuestionsListScreen(
    uiState: QuestionsListUiState,
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    onFilter: (QuestionsListFilter) -> Unit,
    onMediaFilter: (QuestionsListMediaFilter) -> Unit,
    onPointsFilter: (Int?) -> Unit,
    onSort: (QuestionsListSort) -> Unit,
    onOpenQuestion: (String, List<String>) -> Unit,
    onShuffle: (List<String>) -> Unit,
) {
    val questionIds = uiState.items.map { it.id }
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            AppTopBar(stringResource(R.string.questions_list_title), onBack)
        },
    ) { padding ->
        if (uiState.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(Dimen.screenPaddingCompact),
                verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
            ) {
                SearchField(
                    value = uiState.search,
                    onValueChange = onSearch,
                    placeholder = stringResource(
                        R.string.questions_search_placeholder,
                        uiState.allCount,
                    ),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        stringResource(R.string.questions_filters_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    IconButton(onClick = { filtersExpanded = !filtersExpanded }) {
                        Icon(
                            if (filtersExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = stringResource(
                                if (filtersExpanded) R.string.questions_filters_collapse
                                else R.string.questions_filters_expand,
                            ),
                        )
                    }
                }

                if (filtersExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimen.spaceM)) {
                        FilterChipRow(
                            options = persistentListOf(
                                FilterOption(
                                    QuestionsListFilter.All,
                                    stringResource(R.string.questions_filter_all, uiState.allCount),
                                ),
                                FilterOption(
                                    QuestionsListFilter.NeedsRetry,
                                    stringResource(R.string.questions_filter_weak, uiState.needsRetryCount),
                                ),
                                FilterOption(
                                    QuestionsListFilter.Unseen,
                                    stringResource(R.string.questions_filter_unseen, uiState.unseenCount),
                                ),
                                FilterOption(
                                    QuestionsListFilter.Mastered,
                                    stringResource(R.string.questions_filter_mastered, uiState.masteredCount),
                                ),
                            ),
                            selected = uiState.filter,
                            onSelect = onFilter,
                        )

                        Text(
                            stringResource(R.string.questions_media_filter_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilterChipRow(
                            options = persistentListOf(
                                FilterOption(
                                    QuestionsListMediaFilter.All,
                                    stringResource(R.string.questions_media_filter_all),
                                ),
                                FilterOption(
                                    QuestionsListMediaFilter.Image,
                                    stringResource(R.string.questions_media_filter_image, uiState.imageCount),
                                ),
                                FilterOption(
                                    QuestionsListMediaFilter.Video,
                                    stringResource(R.string.questions_media_filter_video, uiState.videoCount),
                                ),
                            ),
                            selected = uiState.mediaFilter,
                            onSelect = onMediaFilter,
                        )

                        Text(
                            stringResource(R.string.questions_points_filter_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilterChipRow(
                            options = persistentListOf(
                                FilterOption<Int?>(
                                    null,
                                    stringResource(R.string.questions_points_filter_all),
                                ),
                                FilterOption(
                                    2,
                                    stringResource(R.string.questions_points_filter_value, 2),
                                ),
                                FilterOption(
                                    3,
                                    stringResource(R.string.questions_points_filter_value, 3),
                                ),
                                FilterOption(
                                    4,
                                    stringResource(R.string.questions_points_filter_value, 4),
                                ),
                                FilterOption(
                                    5,
                                    stringResource(R.string.questions_points_filter_value, 5),
                                ),
                            ),
                            selected = uiState.pointsFilter,
                            onSelect = onPointsFilter,
                        )

                        Text(
                            stringResource(R.string.questions_sort_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilterChipRow(
                            options = persistentListOf(
                                FilterOption(
                                    QuestionsListSort.Default,
                                    stringResource(R.string.questions_sort_default),
                                ),
                                FilterOption(
                                    QuestionsListSort.PointsAscending,
                                    stringResource(R.string.questions_sort_points_asc),
                                ),
                                FilterOption(
                                    QuestionsListSort.PointsDescending,
                                    stringResource(R.string.questions_sort_points_desc),
                                ),
                            ),
                            selected = uiState.sort,
                            onSelect = onSort,
                        )
                    }
                }

                Text(
                    stringResource(R.string.questions_count, uiState.items.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
                ) {
                    items(uiState.items) { row ->
                        QuestionCard(row) { onOpenQuestion(row.id, questionIds) }
                    }
                }

                ExtendedFloatingActionButton(
                    onClick = { onShuffle(questionIds) },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    icon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                    text = { Text(stringResource(R.string.questions_shuffle)) },
                )
            }
        }
    }
}

@Composable
private fun QuestionCard(row: QuestionRow, onOpenQuestion: (String) -> Unit) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        contentPadding = Dimen.cardPadding,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
                Text(
                    stringResource(R.string.questions_card_meta, row.id, row.chapterName),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(R.string.questions_points, row.points),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(row.title, style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(statusLabel(row.status)),
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor(row.status),
                )
                Button(onClick = { onOpenQuestion(row.id) }) {
                    Text(stringResource(actionLabel(row.status)))
                }
            }
    }
}

private fun statusLabel(status: QuestionListStatus): Int = when (status) {
    QuestionListStatus.Unseen -> R.string.questions_status_unseen
    QuestionListStatus.NeedsRetry -> R.string.questions_status_weak
    QuestionListStatus.Mastered -> R.string.questions_status_mastered
    QuestionListStatus.Practiced -> R.string.questions_status_practiced
}

private fun actionLabel(status: QuestionListStatus): Int = when (status) {
    QuestionListStatus.Unseen -> R.string.questions_action_start
    QuestionListStatus.NeedsRetry -> R.string.questions_action_retry
    else -> R.string.questions_action_review
}

@Composable
private fun statusColor(status: QuestionListStatus) = when (status) {
    QuestionListStatus.NeedsRetry -> MaterialTheme.colorScheme.error
    QuestionListStatus.Mastered -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}
