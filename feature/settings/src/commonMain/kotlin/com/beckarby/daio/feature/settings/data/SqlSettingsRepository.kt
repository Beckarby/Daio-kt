package com.beckarby.daio.feature.settings.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.database.User_preferences
import com.beckarby.daio.core.database.User_profile
import com.beckarby.daio.core.designsystem.theme.DaioThemeId
import com.beckarby.daio.core.designsystem.theme.DaioThemeMode
import com.beckarby.daio.feature.settings.domain.model.AppLanguage
import com.beckarby.daio.feature.settings.domain.model.BackupPreferences
import com.beckarby.daio.feature.settings.domain.model.BackupProfile
import com.beckarby.daio.feature.settings.domain.model.CalendarInitialView
import com.beckarby.daio.feature.settings.domain.model.DaioBackupPayload
import com.beckarby.daio.feature.settings.domain.model.FontScalePreset
import com.beckarby.daio.feature.settings.domain.model.UserPreferences
import com.beckarby.daio.feature.settings.domain.model.UserProfile
import com.beckarby.daio.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class SqlSettingsRepository(
    private val database: DaioDatabase,
    private val clock: DaioClock,
) : SettingsRepository {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    override fun observeProfile(userId: String): Flow<UserProfile> =
        database.userSettingsQueries.selectProfileByUser(userId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.firstOrNull()?.toDomain() ?: UserProfile(userId = userId)
            }

    override fun observePreferences(userId: String): Flow<UserPreferences> =
        database.userSettingsQueries.selectPreferencesByUser(userId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.firstOrNull()?.toDomain() ?: UserPreferences()
            }

    override suspend fun saveProfile(userId: String, profile: UserProfile): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            saveProfileInternal(userId, profile)
        }

    private suspend fun saveProfileInternal(userId: String, profile: UserProfile): AppResult<Unit> {
        val trimmedName = profile.fullName.trim()
        val trimmedEmail = profile.email.trim()
        if (trimmedName.length < 2) {
            return AppResult.Failure(AppError.Validation(message = "Ingresa tu nombre completo"))
        }
        if (!trimmedEmail.contains("@")) {
            return AppResult.Failure(AppError.Validation(message = "Ingresa un correo válido"))
        }

        database.userSettingsQueries.upsertProfile(
            user_id = userId,
            full_name = trimmedName,
            email = trimmedEmail,
            email_verified = if (profile.emailVerified) 1L else 0L,
            phone = profile.phone.trim(),
            photo_path = profile.photoPath,
            program_name = profile.programName.trim(),
            current_semester_label = profile.currentSemesterLabel.trim(),
            updated_at = clock.nowMillis(),
        )
        return AppResult.Success(Unit)
    }

    override suspend fun verifyEmail(userId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            val current = observeProfile(userId).first()
            saveProfileInternal(userId, current.copy(emailVerified = true))
        }

    override suspend fun updatePreferences(
        userId: String,
        transform: (UserPreferences) -> UserPreferences,
    ): AppResult<Unit> = withContext(Dispatchers.Default) {
        val current = observePreferences(userId).first()
        val updated = transform(current)
        database.userSettingsQueries.upsertPreferences(
            user_id = userId,
            language_code = updated.language.code,
            push_notifications_enabled = if (updated.pushNotificationsEnabled) 1L else 0L,
            reminder_alerts_enabled = if (updated.reminderAlertsEnabled) 1L else 0L,
            theme_id = updated.themeId.name,
            theme_mode = updated.themeMode.name,
            font_scale_preset = updated.fontScalePreset.name,
            calendar_initial_view = updated.calendarInitialView.name,
            updated_at = clock.nowMillis(),
        )
        AppResult.Success(Unit)
    }

    override suspend fun exportBackupJson(userId: String): AppResult<String> =
        withContext(Dispatchers.Default) {
            exportBackupJsonInternal(userId)
        }

    private suspend fun exportBackupJsonInternal(userId: String): AppResult<String> {
        val profile = observeProfile(userId).first()
        val prefs = observePreferences(userId).first()
        val subjectsCount = database.subjectQueries.selectAllActiveSubjectsByUser(userId).executeAsList().size
        val activePeriodId = database.academicPeriodQueries.selectActiveByUser(userId).executeAsOneOrNull()?.id
        val tasksCount = if (activePeriodId != null) {
            database.taskQueries.selectActiveTasksByPeriod(userId, activePeriodId).executeAsList().size
        } else {
            0
        }
        val eventsCount = if (activePeriodId != null) {
            database.eventQueries.selectActiveEventsByPeriod(userId, activePeriodId).executeAsList().size
        } else {
            0
        }
        val documentsCount = database.documentQueries.selectActiveDocumentsByUser(userId).executeAsList().size

        val payload = DaioBackupPayload(
            version = 1,
            exportedAtMillis = clock.nowMillis(),
            profile = BackupProfile(
                fullName = profile.fullName,
                email = profile.email,
                emailVerified = profile.emailVerified,
                phone = profile.phone,
                programName = profile.programName,
                currentSemesterLabel = profile.currentSemesterLabel,
            ),
            preferences = BackupPreferences(
                languageCode = prefs.language.code,
                pushNotificationsEnabled = prefs.pushNotificationsEnabled,
                reminderAlertsEnabled = prefs.reminderAlertsEnabled,
                themeId = prefs.themeId.name,
                themeMode = prefs.themeMode.name,
                fontScalePreset = prefs.fontScalePreset.name,
                calendarInitialView = prefs.calendarInitialView.name,
            ),
            subjectsCount = subjectsCount,
            tasksCount = tasksCount,
            eventsCount = eventsCount,
            documentsCount = documentsCount,
        )
        return AppResult.Success(json.encodeToString(DaioBackupPayload.serializer(), payload))
    }

    override suspend fun restoreBackupJson(userId: String, rawJson: String): AppResult<Int> =
        withContext(Dispatchers.Default) {
            restoreBackupJsonInternal(userId, rawJson)
        }

    private suspend fun restoreBackupJsonInternal(userId: String, rawJson: String): AppResult<Int> {
        val payload = runCatching {
            json.decodeFromString(DaioBackupPayload.serializer(), rawJson)
        }.getOrElse {
            return AppResult.Failure(AppError.Validation(message = "JSON de respaldo inválido"))
        }

        val themeId = DaioThemeId.entries.firstOrNull { it.name == payload.preferences.themeId }
            ?: DaioThemeId.Monochrome
        val themeMode = DaioThemeMode.entries.firstOrNull { it.name == payload.preferences.themeMode }
            ?: DaioThemeMode.Light

        saveProfile(
            userId = userId,
            profile = UserProfile(
                userId = userId,
                fullName = payload.profile.fullName,
                email = payload.profile.email,
                emailVerified = payload.profile.emailVerified,
                phone = payload.profile.phone,
                photoPath = null,
                programName = payload.profile.programName,
                currentSemesterLabel = payload.profile.currentSemesterLabel,
            ),
        )
        updatePreferences(userId) {
            UserPreferences(
                language = AppLanguage.fromCode(payload.preferences.languageCode),
                pushNotificationsEnabled = payload.preferences.pushNotificationsEnabled,
                reminderAlertsEnabled = payload.preferences.reminderAlertsEnabled,
                themeId = themeId,
                themeMode = themeMode,
                fontScalePreset = FontScalePreset.fromStorage(payload.preferences.fontScalePreset),
                calendarInitialView = CalendarInitialView.fromStorage(payload.preferences.calendarInitialView),
            )
        }
        return AppResult.Success(1)
    }

    override suspend fun deleteAccount(userId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            deleteAccountInternal(userId)
        }

    private suspend fun deleteAccountInternal(userId: String): AppResult<Unit> {
        database.transaction {
            val q = database.userSettingsQueries
            q.deleteNotificationsByUser(userId)
            q.deleteGoogleIntegrationByUser(userId)
            q.deleteLabelsByUser(userId)
            q.deleteDocumentsByUser(userId)
            q.deletePrelationsByUser(userId)
            q.deleteCurriculumCoursesByUser(userId)
            q.deleteCurriculumSemestersByUser(userId)
            q.deleteCurriculaByUser(userId)
            q.deleteEventTopicsByUser(userId)
            q.deleteEventRequirementsByUser(userId)
            q.deleteEventsByUser(userId)
            q.deleteTaskCriteriaByUser(userId)
            q.deleteTaskAttachmentsByUser(userId)
            q.deleteTasksByUser(userId)
            q.deleteEvaluationsByUser(userId)
            q.deleteScheduleBlocksByUser(userId)
            q.deleteSubjectsByUser(userId)
            q.deleteTeachersByUser(userId)
            q.deletePeriodsByUser(userId)
            q.deletePreferencesByUser(userId)
            q.deleteProfileByUser(userId)
        }
        return AppResult.Success(Unit)
    }
}

private fun User_profile.toDomain(): UserProfile = UserProfile(
    userId = user_id,
    fullName = full_name,
    email = email,
    emailVerified = email_verified != 0L,
    phone = phone,
    photoPath = photo_path,
    programName = program_name,
    currentSemesterLabel = current_semester_label,
)

private fun User_preferences.toDomain(): UserPreferences = UserPreferences(
    language = AppLanguage.fromCode(language_code),
    pushNotificationsEnabled = push_notifications_enabled != 0L,
    reminderAlertsEnabled = reminder_alerts_enabled != 0L,
    themeId = DaioThemeId.entries.firstOrNull { it.name == theme_id } ?: DaioThemeId.Monochrome,
    themeMode = DaioThemeMode.entries.firstOrNull { it.name == theme_mode } ?: DaioThemeMode.Light,
    fontScalePreset = FontScalePreset.fromStorage(font_scale_preset),
    calendarInitialView = CalendarInitialView.fromStorage(calendar_initial_view),
)
