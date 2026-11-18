package com.beckarby.daio.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Semantic and priority colors outside the standard Material 3 [ColorScheme].
 */
@Immutable
data class DaioExtendedColors(
    val priorityLow: Color,
    val priorityMedium: Color,
    val priorityHigh: Color,
    val priorityUrgent: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val onInfo: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
)

@Immutable
internal data class DaioThemeSpec(
    val colorScheme: ColorScheme,
    val extended: DaioExtendedColors,
)

val LocalDaioColors = staticCompositionLocalOf<DaioExtendedColors> {
    error("DaioTheme is not provided in the composition tree.")
}

// ============================================================================
// Monochrome (Default & Brand)
// ============================================================================

private val MonochromeLightColorScheme = lightColorScheme(
    primary = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1F1F1F),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF404040),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE5E5E5),
    onSecondaryContainer = Color(0xFF141414),
    tertiary = Color(0xFF595959),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF0F0F0),
    onTertiaryContainer = Color(0xFF1A1A1A),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFF3F3F3),
    onSurfaceVariant = Color(0xFF525252),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF4F4F4),
    surfaceContainerHigh = Color(0xFFECECEC),
    surfaceContainerHighest = Color(0xFFE2E2E2),
    outline = Color(0xFF8A8A8A),
    outlineVariant = Color(0xFFD9D9D9),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val MonochromeDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF2F2F2),
    onPrimary = Color(0xFF111111),
    primaryContainer = Color(0xFF3A3A3A),
    onPrimaryContainer = Color(0xFFF2F2F2),
    inversePrimary = Color(0xFF000000),
    secondary = Color(0xFFC7C7C7),
    onSecondary = Color(0xFF1A1A1A),
    secondaryContainer = Color(0xFF2F2F2F),
    onSecondaryContainer = Color(0xFFE6E6E6),
    tertiary = Color(0xFFA8A8A8),
    onTertiary = Color(0xFF1A1A1A),
    tertiaryContainer = Color(0xFF2A2A2A),
    onTertiaryContainer = Color(0xFFE0E0E0),
    background = Color(0xFF121212),
    onBackground = Color(0xFFEDEDED),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFEDEDED),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFB3B3B3),
    surfaceTint = Color(0xFFF2F2F2),
    inverseSurface = Color(0xFFEDEDED),
    inverseOnSurface = Color(0xFF121212),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF7C7C7C),
    outlineVariant = Color(0xFF3B3B3B),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF323232),
    surfaceDim = Color(0xFF121212),
    surfaceContainerLowest = Color(0xFF1D1D1D),
    surfaceContainerLow = Color(0xFF181818),
    surfaceContainer = Color(0xFF222222),
    surfaceContainerHigh = Color(0xFF292929),
    surfaceContainerHighest = Color(0xFF323232),
)

// ============================================================================
// Violet (Vivid Nightfall)
// ============================================================================

private val VioletLightColorScheme = lightColorScheme(
    primary = Color(0xFF5A189A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF3C096C),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF7B2CBF),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0AAFF),
    onSecondaryContainer = Color(0xFF240046),
    tertiary = Color(0xFF9D4EDD),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF3DCFF),
    onTertiaryContainer = Color(0xFF240046),
    background = Color(0xFFFAF6FE),
    onBackground = Color(0xFF10002B),
    surface = Color(0xFFFAF6FE),
    onSurface = Color(0xFF10002B),
    surfaceVariant = Color(0xFFEFE4FA),
    onSurfaceVariant = Color(0xFF4A3563),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5EDFC),
    surfaceContainer = Color(0xFFEFE4FA),
    surfaceContainerHigh = Color(0xFFE9DAF7),
    surfaceContainerHighest = Color(0xFFE0CCF2),
    outline = Color(0xFF8B72A8),
    outlineVariant = Color(0xFFD8C0EE),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val VioletDarkColorScheme = darkColorScheme(
    primary = Color(0xFFC77DFF),
    onPrimary = Color(0xFF240046),
    primaryContainer = Color(0xFF5A189A),
    onPrimaryContainer = Color(0xFFF3E1FF),
    inversePrimary = Color(0xFF5A189A),
    secondary = Color(0xFFCBAFED),
    onSecondary = Color(0xFF2B1C3B),
    secondaryContainer = Color(0xFF422C59),
    onSecondaryContainer = Color(0xFFEBDEFB),
    tertiary = Color(0xFFF1ACCC),
    onTertiary = Color(0xFF3B192A),
    tertiaryContainer = Color(0xFF5B2A43),
    onTertiaryContainer = Color(0xFFFEDEEC),
    background = Color(0xFF130B1B),
    onBackground = Color(0xFFEAE6EE),
    surface = Color(0xFF130B1B),
    onSurface = Color(0xFFEAE6EE),
    surfaceVariant = Color(0xFF2C2238),
    onSurfaceVariant = Color(0xFFBEB6C9),
    surfaceTint = Color(0xFFC77DFF),
    inverseSurface = Color(0xFFEAE6EE),
    inverseOnSurface = Color(0xFF130B1B),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF8C809A),
    outlineVariant = Color(0xFF463E4F),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF332B3D),
    surfaceDim = Color(0xFF130B1B),
    surfaceContainerLowest = Color(0xFF1F1829),
    surfaceContainerLow = Color(0xFF1A1222),
    surfaceContainer = Color(0xFF241C2E),
    surfaceContainerHigh = Color(0xFF2B2335),
    surfaceContainerHighest = Color(0xFF332B3D),
)

// ============================================================================
// Green
// ============================================================================

private val GreenLightColorScheme = lightColorScheme(
    primary = Color(0xFF007143),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF007D4A),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF1E8E5A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE8DA),
    onSecondaryContainer = Color(0xFF0B1F16),
    tertiary = Color(0xFF2E7D60),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD7EFE3),
    onTertiaryContainer = Color(0xFF0B1F16),
    background = Color(0xFFF5FAF7),
    onBackground = Color(0xFF0B1F16),
    surface = Color(0xFFF5FAF7),
    onSurface = Color(0xFF0B1F16),
    surfaceVariant = Color(0xFFE4EFE9),
    onSurfaceVariant = Color(0xFF3E5A4B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEDF5F0),
    surfaceContainer = Color(0xFFE4EFE9),
    surfaceContainerHigh = Color(0xFFDAE9E1),
    surfaceContainerHighest = Color(0xFFCFE2D8),
    outline = Color(0xFF6F9985),
    outlineVariant = Color(0xFFC3DBCE),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val GreenDarkColorScheme = darkColorScheme(
    primary = Color(0xFF4FB98C),
    onPrimary = Color(0xFF00281A),
    primaryContainer = Color(0xFF00704A),
    onPrimaryContainer = Color(0xFFD9F5E7),
    inversePrimary = Color(0xFF007143),
    secondary = Color(0xFF9ACBAF),
    onSecondary = Color(0xFF132C20),
    secondaryContainer = Color(0xFF1E402F),
    onSecondaryContainer = Color(0xFFD4EBDE),
    tertiary = Color(0xFF91C8D6),
    onTertiary = Color(0xFF0A2B33),
    tertiaryContainer = Color(0xFF15414B),
    onTertiaryContainer = Color(0xFFCFEAF1),
    background = Color(0xFF06130C),
    onBackground = Color(0xFFE1EAE5),
    surface = Color(0xFF06130C),
    onSurface = Color(0xFFE1EAE5),
    surfaceVariant = Color(0xFF1B2C23),
    onSurfaceVariant = Color(0xFFACC0B4),
    surfaceTint = Color(0xFF4FB98C),
    inverseSurface = Color(0xFFE1EAE5),
    inverseOnSurface = Color(0xFF06130C),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF728E7E),
    outlineVariant = Color(0xFF35473D),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF25332B),
    surfaceDim = Color(0xFF06130C),
    surfaceContainerLowest = Color(0xFF121F18),
    surfaceContainerLow = Color(0xFF0C1912),
    surfaceContainer = Color(0xFF16241C),
    surfaceContainerHigh = Color(0xFF1D2B24),
    surfaceContainerHighest = Color(0xFF25332B),
)

// ============================================================================
// Extended Colors
// ============================================================================

private val DefaultExtendedLight = DaioExtendedColors(
    priorityLow = Color(0xFF16A34A),
    priorityMedium = Color(0xFFEAB308),
    priorityHigh = Color(0xFFEA580C),
    priorityUrgent = Color(0xFFDC2626),
    success = Color(0xFF16A34A),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFDCFCE7),
    onSuccessContainer = Color(0xFF14532D),
    warning = Color(0xFFD97706),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF78350F),
    info = Color(0xFF0284C7),
    onInfo = Color(0xFFFFFFFF),
    infoContainer = Color(0xFFE0F2FE),
    onInfoContainer = Color(0xFF0C4A6E),
)

private val DefaultExtendedDark = DaioExtendedColors(
    priorityLow = Color(0xFF4ADE80),
    priorityMedium = Color(0xFFFACC15),
    priorityHigh = Color(0xFFFB923C),
    priorityUrgent = Color(0xFFF87171),
    success = Color(0xFF4ADE80),
    onSuccess = Color(0xFF052E16),
    successContainer = Color(0xFF14532D),
    onSuccessContainer = Color(0xFFDCFCE7),
    warning = Color(0xFFFBBF24),
    onWarning = Color(0xFF451A03),
    warningContainer = Color(0xFF78350F),
    onWarningContainer = Color(0xFFFEF3C7),
    info = Color(0xFF38BDF8),
    onInfo = Color(0xFF082F49),
    infoContainer = Color(0xFF0C4A6E),
    onInfoContainer = Color(0xFFE0F2FE),
)

// Green theme uses blue for Low priority so it stays distinct from the green primary
private val GreenExtendedLight = DefaultExtendedLight.copy(
    priorityLow = Color(0xFF0284C7),
)

private val GreenExtendedDark = DefaultExtendedDark.copy(
    priorityLow = Color(0xFF38BDF8),
)

internal object DaioThemes {
    fun of(themeId: DaioThemeId, darkTheme: Boolean): DaioThemeSpec = when (themeId) {
        DaioThemeId.Monochrome -> DaioThemeSpec(
            colorScheme = if (darkTheme) MonochromeDarkColorScheme else MonochromeLightColorScheme,
            extended = if (darkTheme) DefaultExtendedDark else DefaultExtendedLight,
        )
        DaioThemeId.Violet -> DaioThemeSpec(
            colorScheme = if (darkTheme) VioletDarkColorScheme else VioletLightColorScheme,
            extended = if (darkTheme) DefaultExtendedDark else DefaultExtendedLight,
        )
        DaioThemeId.Green -> DaioThemeSpec(
            colorScheme = if (darkTheme) GreenDarkColorScheme else GreenLightColorScheme,
            extended = if (darkTheme) GreenExtendedDark else GreenExtendedLight,
        )
    }
}
