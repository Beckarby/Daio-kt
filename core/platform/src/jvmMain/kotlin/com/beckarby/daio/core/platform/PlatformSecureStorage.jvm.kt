package com.beckarby.daio.core.platform

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.prefs.Preferences

private class JvmPreferencesSecureStorage : SecureStorage {
    private val prefs = Preferences.userRoot().node("com.beckarby.daio.secure")
    private val key = "session_token"
    private val state = MutableStateFlow(prefs.get(key, null))

    override val tokenFlow: Flow<String?> = state.asStateFlow()

    override suspend fun getToken(): String? = prefs.get(key, null)

    override suspend fun saveToken(token: String) {
        prefs.put(key, token)
        prefs.flush()
        state.value = token
    }

    override suspend fun clearToken() {
        prefs.remove(key)
        prefs.flush()
        state.value = null
    }
}

actual fun createPersistentSecureStorage(): SecureStorage = JvmPreferencesSecureStorage()
