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
    correct = Color(0xFF006C49),
    incorrect = Color(0xFFBA1A1A),
    pending = Color(0xFFB87500),
)

val DarkExtraColors = ExtraColors(
    correct = Color(0xFF81C784),
    incorrect = Color(0xFFFFB4AB),
    pending = Color(0xFFFFB74D),
)

val LocalExtraColors = compositionLocalOf { LightExtraColors }

val LightColors = lightColorScheme(
    primary = Color(0xFF005BBF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1A73E8),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF3B6377),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFBCE6FD),
    onSecondaryContainer = Color(0xFF40687C),
    tertiary = Color(0xFF6B5777),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF846F91),
    onTertiaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFFF9F9FF),
    onBackground = Color(0xFF181C22),
    surface = Color(0xFFF9F9FF),
    onSurface = Color(0xFF181C22),
    surfaceVariant = Color(0xFFE0E2EB),
    onSurfaceVariant = Color(0xFF414754),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F3FC),
    surfaceContainer = Color(0xFFEBEDF7),
    surfaceContainerHigh = Color(0xFFE6E8F1),
    surfaceContainerHighest = Color(0xFFE0E2EB),
    surfaceDim = Color(0xFFD7DAE3),
    surfaceBright = Color(0xFFFFFFFF),
    inverseSurface = Color(0xFF2D3037),
    inverseOnSurface = Color(0xFFEEF0FA),
    inversePrimary = Color(0xFFADC7FF),
    outline = Color(0xFF727785),
    outlineVariant = Color(0xFFC1C6D6),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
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
