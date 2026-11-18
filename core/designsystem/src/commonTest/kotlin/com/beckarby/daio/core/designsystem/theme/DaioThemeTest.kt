package com.beckarby.daio.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class DaioThemeTest {
    @Test
    fun allThemesProduceValidColorSchemes() {
        DaioThemeId.entries.forEach { themeId ->
            val light = DaioThemes.of(themeId, darkTheme = false)
            val dark = DaioThemes.of(themeId, darkTheme = true)
            assertNotEquals(light.colorScheme.background, dark.colorScheme.background)
        }
    }

    @Test
    fun greenThemeUsesDistinctBlueForLowPriority() {
        val greenLight = DaioThemes.of(DaioThemeId.Green, darkTheme = false)
        val violetLight = DaioThemes.of(DaioThemeId.Violet, darkTheme = false)

        assertEquals(Color(0xFF0284C7), greenLight.extended.priorityLow)
        assertNotEquals(violetLight.extended.priorityLow, greenLight.extended.priorityLow)
    }
}
