package com.beckarby.daio.core.platform

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Platform-backed encrypted storage for the opaque session token.
 * Concrete Keystore / Keychain implementations live in platform source sets.
 */
interface SecureStorage {
    val tokenFlow: Flow<String?>
    suspend fun getToken(): String?
    suspend fun saveToken(token: String)
    suspend fun clearToken()
    suspend fun getUserId(): String? = null
    suspend fun saveUserId(userId: String) = Unit
}

/**
 * Ephemeral in-memory implementation used for tests and pre-persistence scaffolding.
 */
class InMemorySecureStorage(initialToken: String? = null) : SecureStorage {
    private val state = MutableStateFlow(initialToken)
    private var cachedUserId: String? = null

    override val tokenFlow: Flow<String?> = state.asStateFlow()

    override suspend fun getToken(): String? = state.value

    override suspend fun saveToken(token: String) {
        state.value = token
    }

    override suspend fun clearToken() {
        cachedUserId = null
        state.value = null
    }

    override suspend fun getUserId(): String? = cachedUserId

    override suspend fun saveUserId(userId: String) {
        cachedUserId = userId
    }
}
