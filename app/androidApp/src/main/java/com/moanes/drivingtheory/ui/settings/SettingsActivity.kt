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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.drivingtheory.generated.generatedLicenseClasses
import com.drivingtheory.model.Language
import com.moanes.drivingtheory.ui.components.AppCard
import com.moanes.drivingtheory.ui.components.AppTopBar
import com.moanes.drivingtheory.ui.components.ChoiceDialog
import com.moanes.drivingtheory.ui.components.IconBadge
import com.moanes.drivingtheory.ui.components.StatusPill
import com.moanes.drivingtheory.ui.theme.Dimen
import com.moanes.drivingtheory.ui.theme.DrivingTheoryTheme
import org.koin.androidx.compose.koinViewModel
import java.util.Locale
import kotlinx.collections.immutable.toImmutableList

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: SettingsViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsState()
            DrivingTheoryTheme {
                SettingsScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onBack = { finish() },
                )
            }
        }
    }

    companion object {
        fun newIntent(context: Context): Intent = Intent(context, SettingsActivity::class.java)
    }
}

private sealed interface SettingsDialog {
    data object AppLanguage : SettingsDialog
    data object QuestionLanguage : SettingsDialog
    data object LicenseClass : SettingsDialog
}

private val languageOptions = Language.entries.toImmutableList()
private val licenseClassOptions = generatedLicenseClasses.toImmutableList()

@Composable
private fun SettingsScreen(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }

    Scaffold(
        topBar = {
            AppTopBar(stringResource(R.string.home_settings), onBack)
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimen.screenPaddingCompact)
                .widthIn(max = Dimen.contentMaxWidth),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            item { ProfileCard(uiState.licenseClass) }
            item {
                SectionHeader(
                    icon = Icons.Default.Language,
                    title = stringResource(R.string.settings_language_audio),
                )
            }
            item {
                SettingsGroup {
                    SettingRow(
                        icon = Icons.Default.Language,
                        title = stringResource(R.string.settings_app_interface),
                        subtitle = stringResource(R.string.settings_app_interface_subtitle),
                        value = languageLabel(uiState.appLanguage),
                        iconBackground = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { dialog = SettingsDialog.AppLanguage },
                    )
                    SettingRow(
                        icon = Icons.Default.School,
                        title = stringResource(R.string.settings_questions_language),
                        subtitle = stringResource(R.string.settings_questions_language_subtitle),
                        value = languageLabel(uiState.questionLanguage),
                        iconBackground = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { dialog = SettingsDialog.QuestionLanguage },
                    )
                }
            }
            item {
                SectionHeader(
                    icon = Icons.Default.VerifiedUser,
                    title = stringResource(R.string.settings_license_authority),
                )
            }
            item {
                LicenseGrid(
                    selectedClass = uiState.licenseClass,
                    onSelect = { dialog = SettingsDialog.LicenseClass },
                )
            }
            item {
                SectionHeader(
                    icon = Icons.Default.Storage,
                    title = stringResource(R.string.settings_data_management),
                )
            }
            item {
                SettingsGroup {
                    SettingRow(
                        icon = Icons.Default.Storage,
                        title = stringResource(R.string.settings_offline_bank),
                        subtitle = stringResource(R.string.settings_offline_subtitle),
                        value = null,
                        iconBackground = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = {},
                    )
                }
            }
            item { FooterCard() }
        }
    }

    dialog?.let { current ->
        val cancelLabel = stringResource(R.string.settings_cancel)
        val dismiss = { dialog = null }
        when (current) {
            SettingsDialog.AppLanguage -> ChoiceDialog(
                title = stringResource(R.string.settings_select_language),
                items = languageOptions,
                selectedItem = uiState.appLanguage,
                cancelLabel = cancelLabel,
                label = { language -> languageLabel(language) },
                onSelect = viewModel::selectAppLanguage,
                onDismiss = dismiss,
            )
            SettingsDialog.QuestionLanguage -> ChoiceDialog(
                title = stringResource(R.string.settings_select_language),
                items = languageOptions,
                selectedItem = uiState.questionLanguage,
                cancelLabel = cancelLabel,
                label = { language -> languageLabel(language) },
                onSelect = viewModel::selectQuestionLanguage,
                onDismiss = dismiss,
            )
            SettingsDialog.LicenseClass -> ChoiceDialog(
                title = stringResource(R.string.settings_select_class),
                items = licenseClassOptions,
                selectedItem = uiState.licenseClass,
                cancelLabel = cancelLabel,
                label = { licenseClass ->
                    stringResource(R.string.settings_license_class, licenseClass)
                },
                onSelect = viewModel::selectLicenseClass,
                onDismiss = dismiss,
            )
        }
    }
}

private fun languageLabel(language: Language): String {
    val locale = Locale.forLanguageTag(language.code)
    return locale.getDisplayName(locale)
}

@Composable
private fun ProfileCard(licenseClass: String) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentPadding = Dimen.cardPadding,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            IconBadge(
                icon = Icons.Default.Person,
                size = 64.dp,
                iconSize = 32.dp,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Column(verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS)) {
                Text(
                    stringResource(R.string.settings_profile_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                StatusPill(
                    text = stringResource(R.string.settings_profile_subtitle, licenseClass),
                    containerColor = MaterialTheme.colorScheme.primaryFixed,
                    contentColor = MaterialTheme.colorScheme.onPrimaryFixed,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = Dimen.spaceXS,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS),
        content = content,
    )
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    value: String?,
    iconBackground: Color,
    iconTint: Color,
    onClick: () -> Unit,
) {
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(20.dp),
        contentPadding = 14.dp,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            IconBadge(
                icon = icon,
                size = 40.dp,
                iconSize = 24.dp,
                shape = CircleShape,
                containerColor = iconBackground,
                contentColor = iconTint,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (value != null) {
                StatusPill(
                    text = value,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

@Composable
private fun InfoNote(text: String) {
    Surface(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LicenseGrid(
    selectedClass: String,
    onSelect: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
        generatedLicenseClasses.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS)) {
                row.forEach { licenseClass ->
                    LicenseCard(
                        licenseClass = licenseClass,
                        selected = licenseClass == selectedClass,
                        onClick = onSelect,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) {
                    Box(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun LicenseCard(
    licenseClass: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    AppCard(
        modifier = modifier
            .heightIn(min = 112.dp)
            .clickable(onClick = onClick),
        containerColor = containerColor,
        contentPadding = Dimen.cardPadding,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        IconBadge(
            icon = Icons.Default.DirectionsCar,
            size = 36.dp,
            iconSize = 20.dp,
            containerColor = if (selected) {
                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            contentColor = contentColor,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.settings_license_class, licenseClass),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
            )
            if (selected) {
                StatusPill(
                    text = stringResource(R.string.settings_license_active),
                    containerColor = MaterialTheme.colorScheme.onPrimary,
                    contentColor = MaterialTheme.colorScheme.primary,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun FooterCard() {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentPadding = Dimen.cardPaddingLarge,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceXS),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconBadge(
            icon = Icons.Default.CheckCircle,
            size = 40.dp,
            iconSize = 24.dp,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
            stringResource(R.string.settings_footer, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}
