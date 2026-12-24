package com.beckarby.daio.feature.settings.domain.repository

import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.feature.settings.domain.model.UserPreferences
import com.beckarby.daio.feature.settings.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun observeProfile(userId: String): Flow<UserProfile>

    fun observePreferences(userId: String): Flow<UserPreferences>

    suspend fun saveProfile(userId: String, profile: UserProfile): AppResult<Unit>

    suspend fun changePassword(currentPassword: String, newPassword: String): AppResult<Unit> =
        AppResult.Success(Unit)

    suspend fun uploadProfilePhoto(userId: String, localPath: String, fileName: String): AppResult<String?> =
        AppResult.Success(localPath)

    suspend fun updatePreferences(
        userId: String,
        transform: (UserPreferences) -> UserPreferences,
    ): AppResult<Unit>

    suspend fun exportBackupJson(userId: String): AppResult<String>

    suspend fun restoreBackupJson(userId: String, rawJson: String): AppResult<Int>

    suspend fun deleteAccount(userId: String): AppResult<Unit>
}
