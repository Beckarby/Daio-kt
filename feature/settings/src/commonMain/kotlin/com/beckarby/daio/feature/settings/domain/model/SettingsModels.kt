package com.beckarby.daio.feature.settings.domain.model

import com.beckarby.daio.core.designsystem.theme.DaioThemeId
import com.beckarby.daio.core.designsystem.theme.DaioThemeMode
import kotlinx.serialization.Serializable

enum class AppLanguage(val code: String, val label: String) {
    Spanish("es", "Español (LATAM)"),
    English("en", "English (US)");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: Spanish
    }
}

enum class FontScalePreset(val label: String, val scale: Float) {
    Compact("Compacto", 0.9f),
    Normal("Normal", 1.0f),
    Large("Grande", 1.15f);

    companion object {
        fun fromStorage(value: String): FontScalePreset =
            entries.firstOrNull { it.name == value } ?: Normal
    }
}

enum class CalendarInitialView(val label: String) {
    Week("Semanal"),
    Month("Mensual");

    companion object {
        fun fromStorage(value: String): CalendarInitialView =
            entries.firstOrNull { it.name == value } ?: Week
    }
}

data class UserProfile(
    val userId: String = "local-user",
    val fullName: String = "Estudiante DAIO",
    val email: String = "estudiante@daio.app",
    val emailVerified: Boolean = false,
    val phone: String = "",
    val photoPath: String? = null,
    val programName: String = "Ingeniería de Sistemas",
    val currentSemesterLabel: String = "Semestre actual",
)

data class UserPreferences(
    val language: AppLanguage = AppLanguage.Spanish,
    val pushNotificationsEnabled: Boolean = true,
    val reminderAlertsEnabled: Boolean = true,
    val themeId: DaioThemeId = DaioThemeId.Monochrome,
    val themeMode: DaioThemeMode = DaioThemeMode.Light,
    val fontScalePreset: FontScalePreset = FontScalePreset.Normal,
    val calendarInitialView: CalendarInitialView = CalendarInitialView.Week,
)

@Serializable
data class DaioBackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long,
    val profile: BackupProfile,
    val preferences: BackupPreferences,
    val subjectsCount: Int = 0,
    val tasksCount: Int = 0,
    val eventsCount: Int = 0,
    val documentsCount: Int = 0,
)

@Serializable
data class BackupProfile(
    val fullName: String,
    val email: String,
    val emailVerified: Boolean,
    val phone: String,
    val programName: String,
    val currentSemesterLabel: String,
)

@Serializable
data class BackupPreferences(
    val languageCode: String,
    val pushNotificationsEnabled: Boolean,
    val reminderAlertsEnabled: Boolean,
    val themeId: String,
    val themeMode: String,
    val fontScalePreset: String,
    val calendarInitialView: String,
)
