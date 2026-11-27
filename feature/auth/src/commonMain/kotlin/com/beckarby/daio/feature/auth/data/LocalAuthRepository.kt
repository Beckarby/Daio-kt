package com.beckarby.daio.feature.auth.data

import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.platform.SecureStorage
import com.beckarby.daio.feature.auth.domain.model.AuthSession
import com.beckarby.daio.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map

/**
 * Local/stub implementation of [AuthRepository] backed by [SecureStorage].
 * Ready to be swapped or extended with Ktor remote calls in Phase 2.
 */
class LocalAuthRepository(
    private val secureStorage: SecureStorage,
) : AuthRepository {

    private data class StoredUser(
        val fullName: String,
        val email: String,
        val password: String,
    )

    private val users = mutableMapOf<String, StoredUser>()
    private val _sessionExpiredEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override val isAuthenticated: Flow<Boolean> =
        secureStorage.tokenFlow.map { !it.isNullOrBlank() }

    override val sessionExpiredEvents: Flow<Unit> =
        _sessionExpiredEvents.asSharedFlow()

    override suspend fun login(
        email: String,
        password: String,
        rememberSession: Boolean,
    ): AppResult<AuthSession> {
        val normalized = email.lowercase()
        val registered = users[normalized]
        if (registered != null && registered.password != password) {
            return AppResult.Failure(
                AppError.Validation(
                    fieldErrors = mapOf("password" to "Contraseña incorrecta"),
                ),
            )
        }
        val name = registered?.fullName ?: normalized.substringBefore('@')
        val token = "daio-token-${normalized.hashCode()}"
        secureStorage.saveToken(token)
        return AppResult.Success(
            AuthSession(
                token = token,
                email = normalized,
                fullName = name,
            ),
        )
    }

    override suspend fun register(
        fullName: String,
        email: String,
        password: String,
    ): AppResult<AuthSession> {
        val normalized = email.lowercase()
        if (users.containsKey(normalized)) {
            return AppResult.Failure(
                AppError.Validation(
                    fieldErrors = mapOf("email" to "Este correo ya está registrado"),
                ),
            )
        }
        users[normalized] = StoredUser(
            fullName = fullName,
            email = normalized,
            password = password,
        )
        val token = "daio-token-${normalized.hashCode()}"
        secureStorage.saveToken(token)
        return AppResult.Success(
            AuthSession(
                token = token,
                email = normalized,
                fullName = fullName,
            ),
        )
    }

    override suspend fun requestPasswordReset(email: String): AppResult<Unit> {
        return AppResult.Success(Unit)
    }

    override suspend fun resetPassword(
        token: String,
        newPassword: String,
    ): AppResult<Unit> {
        return AppResult.Success(Unit)
    }

    override suspend fun logout(): AppResult<Unit> {
        secureStorage.clearToken()
        return AppResult.Success(Unit)
    }

    override suspend fun continueOffline(): AppResult<AuthSession> {
        val token = "daio-offline-session"
        secureStorage.saveToken(token)
        return AppResult.Success(
            AuthSession(
                token = token,
                email = "",
                fullName = "Modo Offline",
            ),
        )
    }

    override suspend fun simulateSessionExpired() {
        secureStorage.clearToken()
        _sessionExpiredEvents.tryEmit(Unit)
    }
}
