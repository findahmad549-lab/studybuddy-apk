package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ObsidianAcademicColorScheme = darkColorScheme(
    primary = AcademicSky,
    onPrimary = OnAcademicSky,
    primaryContainer = AcademicSkyDark,
    onPrimaryContainer = AcademicSkyLight,
    secondary = AcademicIndigo,
    onSecondary = OnAcademicIndigo,
    secondaryContainer = AcademicIndigoDark,
    onSecondaryContainer = AcademicIndigoLight,
    tertiary = VaultEmerald,
    onTertiary = OnAcademicSky,
    tertiaryContainer = VaultEmeraldDark,
    onTertiaryContainer = VaultEmeraldLight,
    background = MidnightBg,
    onBackground = SlateTextPrimary,
    surface = SlateSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = SlateCard,
    onSurfaceVariant = SlateTextMuted,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateCard,
    surfaceContainerHigh = SlateCardElevated,
    outline = SlateBorder,
    outlineVariant = SlateBorderSubtle,
    error = RoseError,
    onError = RoseErrorContainer,
    errorContainer = RoseErrorContainer,
    onErrorContainer = RoseErrorText
)

@Composable
fun StudyHubTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ObsidianAcademicColorScheme,
        typography = StudyHubTypography,
        content = content
    )
}
