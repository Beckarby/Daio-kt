package com.beckarby.daio.feature.settings

import com.beckarby.daio.core.designsystem.theme.DaioThemeId
import com.beckarby.daio.core.designsystem.theme.DaioThemeMode
import com.beckarby.daio.feature.settings.domain.model.AppLanguage
import com.beckarby.daio.feature.settings.domain.model.BackupPreferences
import com.beckarby.daio.feature.settings.domain.model.BackupProfile
import com.beckarby.daio.feature.settings.domain.model.CalendarInitialView
import com.beckarby.daio.feature.settings.domain.model.DaioBackupPayload
import com.beckarby.daio.feature.settings.domain.model.FontScalePreset
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsBackupTest {
    @Test
    fun roundTripsBackupJsonAndMapsLanguageAndFontPresets() {
        val json = Json { prettyPrint = true }
        val payload = DaioBackupPayload(
            version = 1,
            exportedAtMillis = 1_700_000_000_000L,
            profile = BackupProfile(
                fullName = "David Morales",
                email = "david@daio.app",
                emailVerified = true,
                phone = "+57 310 987 6543",
                programName = "Ingeniería de Sistemas",
                currentSemesterLabel = "7mo Semestre",
            ),
            preferences = BackupPreferences(
                languageCode = AppLanguage.English.code,
                pushNotificationsEnabled = true,
                reminderAlertsEnabled = false,
                themeId = DaioThemeId.Violet.name,
                themeMode = DaioThemeMode.Dark.name,
                fontScalePreset = FontScalePreset.Large.name,
                calendarInitialView = CalendarInitialView.Month.name,
            ),
            subjectsCount = 5,
            tasksCount = 12,
        )

        val encoded = json.encodeToString(DaioBackupPayload.serializer(), payload)
        val decoded = json.decodeFromString(DaioBackupPayload.serializer(), encoded)

        assertEquals(AppLanguage.English, AppLanguage.fromCode(decoded.preferences.languageCode))
        assertEquals(FontScalePreset.Large, FontScalePreset.fromStorage(decoded.preferences.fontScalePreset))
        assertEquals(CalendarInitialView.Month, CalendarInitialView.fromStorage(decoded.preferences.calendarInitialView))
        assertEquals("David Morales", decoded.profile.fullName)
    }
}
