package com.beckarby.daio.feature.auth.domain.repository

import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.feature.auth.domain.model.AuthSession
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val isAuthenticated: Flow<Boolean>
    val sessionExpiredEvents: Flow<Unit>

    suspend fun login(
        email: String,
        password: String,
        rememberSession: Boolean,
    ): AppResult<AuthSession>

    suspend fun register(
        fullName: String,
        email: String,
        password: String,
    ): AppResult<AuthSession>

    suspend fun requestPasswordReset(email: String): AppResult<Unit>

    suspend fun resetPassword(
        token: String,
        newPassword: String,
    ): AppResult<Unit>

    suspend fun logout(): AppResult<Unit>

    suspend fun continueOffline(): AppResult<AuthSession>

    suspend fun simulateSessionExpired()
}
