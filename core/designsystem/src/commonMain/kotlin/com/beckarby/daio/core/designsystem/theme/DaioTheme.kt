package com.beckarby.daio.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember

/**
 * Root theme wrapper for DAIO.
 */
@Composable
fun DaioTheme(
    themeId: DaioThemeId = DaioThemeId.Monochrome,
    themeMode: DaioThemeMode = DaioThemeMode.Auto,
    fontScale: Float = 1f,
    languageCode: String = "es",
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        DaioThemeMode.Light -> false
        DaioThemeMode.Dark -> true
        DaioThemeMode.Auto -> isSystemInDarkTheme()
    }
    val spec = remember(themeId, darkTheme) { DaioThemes.of(themeId = themeId, darkTheme = darkTheme) }
    val interFontFamily = daioInterFontFamily()
    val typography = remember(fontScale, interFontFamily) {
        daioTypography(scale = fontScale, fontFamily = interFontFamily)
    }
    val strings = remember(languageCode) { daioStringsFor(languageCode) }

    CompositionLocalProvider(
        LocalDaioColors provides spec.extended,
        LocalDaioStrings provides strings,
    ) {
        MaterialTheme(
            colorScheme = spec.colorScheme,
            typography = typography,
            shapes = DaioShapes,
            content = content,
        )
    }
}

object DaioTheme {
    val colors: DaioExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDaioColors.current

    val strings: DaioStrings
        @Composable
        @ReadOnlyComposable
        get() = LocalDaioStrings.current

    val spacing: DaioSpacing
        get() = DaioSpacing
}
