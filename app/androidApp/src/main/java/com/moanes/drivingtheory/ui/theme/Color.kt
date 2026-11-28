package com.moanes.drivingtheory.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

data class ExtraColors(
    val correct: Color,
    val incorrect: Color,
    val pending: Color,
)

val LightExtraColors = ExtraColors(
    correct = Color(0xFF1B5E20),
    incorrect = Color(0xFFB3261E),
    pending = Color(0xFF8A4B00),
)

val DarkExtraColors = ExtraColors(
    correct = Color(0xFF81C784),
    incorrect = Color(0xFFFFB4AB),
    pending = Color(0xFFFFB74D),
)

val LocalExtraColors = compositionLocalOf { LightExtraColors }

val LightColors = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7E3FA),
    onPrimaryContainer = Color(0xFF001D3D),
    secondary = Color(0xFF00695C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFB2DFDB),
    onSecondaryContainer = Color(0xFF00382F),
    tertiary = Color(0xFFF57C00),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFFFFE0B2),
    onTertiaryContainer = Color(0xFF3D2500),
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF101828),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF101828),
    surfaceVariant = Color(0xFFE8EEF7),
    onSurfaceVariant = Color(0xFF475467),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F9FC),
    surfaceContainer = Color(0xFFF0F4FA),
    surfaceContainerHigh = Color(0xFFE8EEF7),
    surfaceContainerHighest = Color(0xFFDDE5F0),
    surfaceDim = Color(0xFFD7DBE3),
    surfaceBright = Color(0xFFFFFFFF),
    inverseSurface = Color(0xFF101828),
    inverseOnSurface = Color(0xFFE6EDF7),
    inversePrimary = Color(0xFF9DC3FF),
    outline = Color(0xFF98A2B3),
    outlineVariant = Color(0xFFC6D0DE),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    scrim = Color(0xFF000000),
)

val DarkColors = darkColorScheme(
    primary = Color(0xFF9DC3FF),
    onPrimary = Color(0xFF003366),
    primaryContainer = Color(0xFF004E92),
    onPrimaryContainer = Color(0xFFD7E3FA),
    secondary = Color(0xFF80DECA),
    onSecondary = Color(0xFF00382F),
    secondaryContainer = Color(0xFF005047),
    onSecondaryContainer = Color(0xFFB2DFDB),
    tertiary = Color(0xFFFFB74D),
    onTertiary = Color(0xFF3D2500),
    tertiaryContainer = Color(0xFF7A4A00),
    onTertiaryContainer = Color(0xFFFFE0B2),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFE6EDF7),
    surface = Color(0xFF111B2E),
    onSurface = Color(0xFFE6EDF7),
    surfaceVariant = Color(0xFF1E2A40),
    onSurfaceVariant = Color(0xFFB4C0D3),
    surfaceContainerLowest = Color(0xFF070C16),
    surfaceContainerLow = Color(0xFF0E1729),
    surfaceContainer = Color(0xFF182338),
    surfaceContainerHigh = Color(0xFF222F47),
    surfaceContainerHighest = Color(0xFF2D3C57),
    surfaceDim = Color(0xFF0B1220),
    surfaceBright = Color(0xFF25334B),
    inverseSurface = Color(0xFFE6EDF7),
    inverseOnSurface = Color(0xFF101828),
    inversePrimary = Color(0xFF1565C0),
    outline = Color(0xFF596579),
    outlineVariant = Color(0xFF3A465A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    scrim = Color(0xFF000000),
)
