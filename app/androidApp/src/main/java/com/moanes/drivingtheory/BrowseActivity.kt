package com.moanes.drivingtheory

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moanes.drivingtheory.ui.components.AppTopBar
import com.moanes.drivingtheory.ui.theme.Dimen
import com.moanes.drivingtheory.ui.theme.DrivingTheoryTheme
import org.koin.androidx.compose.koinViewModel

const val EXTRA_BROWSE_MODE = "browse_mode"

class BrowseActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: BrowseViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsState()
            DrivingTheoryTheme {
                BrowseScreen(
                    uiState = uiState,
                    onBack = { finish() },
                    onOpenTheme = { theme ->
                        startActivity(
                            QuestionsListActivity.newIntent(context = this, themeId = theme.id),
                        )
                    },
                    onOpenChapter = { chapter ->
                        startActivity(
                            QuestionsListActivity.newIntent(
                                context = this,
                                themeId = chapter.themeId,
                                chapterId = chapter.id,
                            ),
                        )
                    },
                )
            }
        }
    }

    companion object {
        fun newIntent(context: Context, mode: BrowseMode): Intent =
            Intent(context, BrowseActivity::class.java).putExtra(EXTRA_BROWSE_MODE, mode.name)
    }
}

@Composable
private fun BrowseScreen(
    uiState: BrowseUiState,
    onBack: () -> Unit,
    onOpenTheme: (BrowseThemeRow) -> Unit,
    onOpenChapter: (BrowseChapterRow) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(BrowseFilter.All) }
    var expandedIds by remember { mutableStateOf(emptySet<String>()) }

    LaunchedEffect(uiState.mode, uiState.themes) {
        if (uiState.themes.isNotEmpty() && expandedIds.isEmpty()) {
            expandedIds = if (uiState.mode == BrowseMode.Chapters) {
                uiState.themes.map { it.id }.toSet()
            } else {
                setOf(uiState.themes.first().id)
            }
        }
    }

    val reviewCount = uiState.themes.sumOf { theme ->
        theme.chapters.count { it.flaggedCount > 0 }
    }
    val masteredCount = uiState.themes.sumOf { theme ->
        theme.chapters.count { it.masteryPercent == 100 }
    }
    val shownThemes = uiState.themes
        .map { theme ->
            theme.copy(
                chapters = theme.chapters.filter { chapter ->
                    val matchesSearch = search.isBlank() ||
                        theme.name.contains(search, ignoreCase = true) ||
                        chapter.name.contains(search, ignoreCase = true)
                    val matchesFilter = when (filter) {
                        BrowseFilter.All -> true
                        BrowseFilter.Review -> chapter.flaggedCount > 0
                        BrowseFilter.Mastered -> chapter.masteryPercent == 100
                    }
                    matchesSearch && matchesFilter
                },
            )
        }
        .filter { it.chapters.isNotEmpty() }

    Scaffold(
        topBar = {
            AppTopBar(stringResource(R.string.browse_screen_title), onBack)
        },
    ) { padding ->
        if (uiState.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(Dimen.screenPaddingCompact),
                verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
            ) {
                item { BrowseHero(uiState) }
                item {
                    BrowseSearchAndFilter(
                        search = search,
                        onSearch = { search = it },
                        filter = filter,
                        onFilter = { filter = it },
                        themeCount = uiState.themes.size,
                        reviewCount = reviewCount,
                        masteredCount = masteredCount,
                    )
                }
                item { BrowseTipCard() }
                items(shownThemes, key = { it.id }) { theme ->
                    BrowseThemeCard(
                        theme = theme,
                        expanded = expandedIds.contains(theme.id),
                        onToggle = {
                            expandedIds = if (expandedIds.contains(theme.id)) {
                                expandedIds - theme.id
                            } else {
                                expandedIds + theme.id
                            }
                        },
                        onOpenTheme = { onOpenTheme(theme) },
                        onOpenChapter = onOpenChapter,
                    )
                }
            }
        }
    }
}

@Composable
private fun BrowseHero(uiState: BrowseUiState) {
    val summary = uiState.summary
    val percent = when {
        summary == null || summary.total == 0 -> 0
        else -> summary.mastered * 100 / summary.total
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.padding(Dimen.cardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column {
                    Text(
                        stringResource(R.string.browse_theory_curriculum),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.browse_license_class, uiState.licenseClass),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        stringResource(R.string.browse_car_van),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                Column(
                    modifier = Modifier.padding(Dimen.cardPadding),
                    verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            stringResource(R.string.home_zone_mastered, summary?.mastered ?: 0),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = Dimen.spaceXS, bottom = 4.dp),
                        )
                        Text(
                            stringResource(
                                R.string.browse_solved_count,
                                summary?.answered ?: 0,
                                summary?.total ?: 0,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = Dimen.spaceS, bottom = 3.dp),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { percent / 100f },
                        modifier = Modifier.fillMaxWidth().height(10.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
                BrowseStat(
                    value = uiState.themes.size,
                    label = stringResource(R.string.browse_themes_stat),
                    modifier = Modifier.weight(1f),
                )
                BrowseStat(
                    value = uiState.themes.sumOf { it.chapterCount },
                    label = stringResource(R.string.browse_chapters_stat),
                    modifier = Modifier.weight(1f),
                )
                BrowseStat(
                    value = summary?.needsRetry ?: 0,
                    label = stringResource(R.string.browse_flagged_stat),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BrowseStat(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier.padding(vertical = Dimen.spaceM),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS),
        ) {
            Text(value.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BrowseSearchAndFilter(
    search: String,
    onSearch: (String) -> Unit,
    filter: BrowseFilter,
    onFilter: (BrowseFilter) -> Unit,
    themeCount: Int,
    reviewCount: Int,
    masteredCount: Int,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
        OutlinedTextField(
            value = search,
            onValueChange = onSearch,
            placeholder = { Text(stringResource(R.string.browse_search_placeholder)) },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth(),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
            item {
                FilterChip(
                    selected = filter == BrowseFilter.All,
                    onClick = { onFilter(BrowseFilter.All) },
                    label = { Text(stringResource(R.string.browse_filter_all, themeCount)) },
                )
            }
            item {
                FilterChip(
                    selected = filter == BrowseFilter.Review,
                    onClick = { onFilter(BrowseFilter.Review) },
                    label = { Text(stringResource(R.string.browse_filter_review, reviewCount)) },
                )
            }
            item {
                FilterChip(
                    selected = filter == BrowseFilter.Mastered,
                    onClick = { onFilter(BrowseFilter.Mastered) },
                    label = { Text(stringResource(R.string.browse_filter_mastered, masteredCount)) },
                )
            }
        }
    }
}

@Composable
private fun BrowseTipCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(Dimen.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceM),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("T", style = MaterialTheme.typography.titleLarge)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS)) {
                Text(
                    stringResource(R.string.browse_exam_strategy),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    stringResource(R.string.browse_strategy_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BrowseThemeCard(
    theme: BrowseThemeRow,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenChapter: (BrowseChapterRow) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.padding(Dimen.cardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            Row(
                modifier = Modifier.clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimen.spaceM),
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "T",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.browse_theme_number, theme.number),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        theme.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.browse_question_count, theme.questionCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                stringResource(R.string.browse_mastered_percent, theme.masteryPercent),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                Text(if (expanded) "⌃" else "⌄", style = MaterialTheme.typography.titleLarge)
            }
            if (expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
                    theme.chapters.forEach { chapter ->
                        BrowseChapterCard(chapter, onOpenChapter)
                    }
                    TextButton(onClick = onOpenTheme, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.browse_practice_theme))
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseChapterCard(
    chapter: BrowseChapterRow,
    onOpenChapter: (BrowseChapterRow) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(Dimen.cardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.browse_chapter_number, chapter.number),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        chapter.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    "${chapter.masteryPercent}%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            LinearProgressIndicator(
                progress = { chapter.masteryPercent / 100f },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    stringResource(
                        R.string.browse_solved_count,
                        chapter.solvedCount,
                        chapter.questionCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (chapter.flaggedCount > 0) {
                    Text(
                        stringResource(R.string.browse_flags, chapter.flaggedCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Button(
                onClick = { onOpenChapter(chapter) },
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimen.buttonMinHeight),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Text(stringResource(R.string.browse_practice))
            }
        }
    }
}
