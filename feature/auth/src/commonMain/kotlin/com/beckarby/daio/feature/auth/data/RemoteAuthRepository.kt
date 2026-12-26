package com.beckarby.daio.feature.auth.data

import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.network.DaioApiClient
import com.beckarby.daio.core.platform.SecureStorage
import com.beckarby.daio.feature.auth.domain.model.AuthSession
import com.beckarby.daio.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

/**
 * AuthRepository backed by `daio-back` (`/api/v1/auth/...`) with graceful offline fallback
 * to [LocalAuthRepository] when the server is unreachable.
 */
class RemoteAuthRepository(
    private val apiClient: DaioApiClient,
    private val secureStorage: SecureStorage,
    private val localFallback: LocalAuthRepository = LocalAuthRepository(secureStorage),
) : AuthRepository {

    override val isAuthenticated: Flow<Boolean> = localFallback.isAuthenticated
    override val sessionExpiredEvents: Flow<Unit> = localFallback.sessionExpiredEvents

    override suspend fun login(
        email: String,
        password: String,
        rememberSession: Boolean,
    ): AppResult<AuthSession> {
        return when (val res = apiClient.login(username = email, password = password)) {
            is AppResult.Success -> {
                val dto = res.value
                val resolvedUserId = dto.user.users_id.ifBlank { "local-user" }
                secureStorage.saveUserId(resolvedUserId)
                secureStorage.saveToken(dto.token)
                AppResult.Success(
                    AuthSession(
                        token = dto.token,
                        email = dto.user.users_username,
                        fullName = "${dto.user.users_first_name} ${dto.user.users_last_name}".trim(),
                        userId = resolvedUserId,
                    ),
                )
            }
            is AppResult.Failure -> when (res.error) {
                is AppError.Network -> AppResult.Failure(
                    AppError.Validation(
                        message = "Sin conexión con el servidor. Verifica tu internet o usa «Continuar sin conexión».",
                    ),
                )
                else -> res
            }
        }
    }

    override suspend fun register(
        fullName: String,
        email: String,
        password: String,
    ): AppResult<AuthSession> {
        val parts = fullName.trim().split(Regex("\\s+"), limit = 2)
        val firstName = parts.firstOrNull().orEmpty().ifBlank { "Usuario" }
        val lastName = parts.getOrNull(1).orEmpty().ifBlank { "DAIO" }

        return when (val res = apiClient.register(email, password, firstName, lastName)) {
            is AppResult.Success -> {
                val dto = res.value
                val resolvedUserId = dto.user.users_id.ifBlank { "local-user" }
                secureStorage.saveUserId(resolvedUserId)
                secureStorage.saveToken(dto.token)
                AppResult.Success(
                    AuthSession(
                        token = dto.token,
                        email = dto.user.users_username,
                        fullName = "${dto.user.users_first_name} ${dto.user.users_last_name}".trim(),
                        userId = resolvedUserId,
                    ),
                )
            }
            is AppResult.Failure -> when (res.error) {
                is AppError.Network -> AppResult.Failure(
                    AppError.Validation(
                        message = "Sin conexión con el servidor. Verifica tu internet o usa «Continuar sin conexión».",
                    ),
                )
                else -> res
            }
        }
    }

    override suspend fun requestPasswordReset(email: String): AppResult<Unit> =
        localFallback.requestPasswordReset(email)

    override suspend fun resetPassword(token: String, newPassword: String): AppResult<Unit> =
        localFallback.resetPassword(token, newPassword)

    override suspend fun logout(): AppResult<Unit> {
        val token = secureStorage.getToken()
        if (!token.isNullOrBlank() && token != "daio-offline-session" && !token.startsWith("daio-token-")) {
            apiClient.logout()
        }
        return localFallback.logout()
    }

    override suspend fun continueOffline(): AppResult<AuthSession> {
        secureStorage.saveUserId("local-user")
        return localFallback.continueOffline()
    }

    override suspend fun simulateSessionExpired() {
        localFallback.simulateSessionExpired()
    }
}
