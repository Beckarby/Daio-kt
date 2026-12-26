package com.beckarby.daio.core.platform

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private class AndroidKeystoreSecureStorage(
    context: Context,
) : SecureStorage {

    private val prefs = context.getSharedPreferences("daio_secure_prefs", Context.MODE_PRIVATE)
    private val keyAlias = "daio_session_key"
    private val tokenKey = "encrypted_session_token"
    private val ivKey = "encrypted_session_iv"
    private val userIdKey = "session_user_id"

    private val state = MutableStateFlow(readDecryptedToken())

    override val tokenFlow: Flow<String?> = state.asStateFlow()

    override suspend fun getToken(): String? = readDecryptedToken()

    override suspend fun saveToken(token: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString(tokenKey, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString(ivKey, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
        state.value = token
    }

    override suspend fun clearToken() {
        prefs.edit().remove(tokenKey).remove(ivKey).remove(userIdKey).apply()
        state.value = null
    }

    override suspend fun getUserId(): String? = prefs.getString(userIdKey, null)

    override suspend fun saveUserId(userId: String) {
        prefs.edit().putString(userIdKey, userId).apply()
    }

    private fun readDecryptedToken(): String? {
        val encryptedB64 = prefs.getString(tokenKey, null) ?: return null
        val ivB64 = prefs.getString(ivKey, null) ?: return null
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            val decrypted = cipher.doFinal(Base64.decode(encryptedB64, Base64.NO_WRAP))
            String(decrypted, Charsets.UTF_8)
        }.getOrNull()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}

actual fun createPersistentSecureStorage(): SecureStorage =
    AndroidKeystoreSecureStorage(PlatformContextHolder.requireContext())
