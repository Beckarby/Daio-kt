package com.beckarby.daio.core.platform

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class IosKeychainSecureStorage : SecureStorage {
    private val service = "com.beckarby.daio.secure"
    private val tokenAccount = "session_token"
    private val userIdAccount = "session_user_id"
    private val state = MutableStateFlow(readKeychainValue(tokenAccount))

    override val tokenFlow: Flow<String?> = state.asStateFlow()

    override suspend fun getToken(): String? = readKeychainValue(tokenAccount)

    override suspend fun saveToken(token: String) {
        saveKeychainValue(tokenAccount, token)
        state.value = token
    }

    override suspend fun clearToken() {
        deleteKeychainValue(tokenAccount)
        deleteKeychainValue(userIdAccount)
        state.value = null
    }

    override suspend fun getUserId(): String? = readKeychainValue(userIdAccount)

    override suspend fun saveUserId(userId: String) {
        saveKeychainValue(userIdAccount, userId)
    }

    private fun saveKeychainValue(account: String, value: String) {
        deleteKeychainValue(account)
        val data = NSString.create(string = value).dataUsingEncoding(NSUTF8StringEncoding) ?: return
        val retained = mutableListOf<CFTypeRef?>()
        val query = CFDictionaryCreateMutable(null, 4, null, null)
        try {
            val serviceRef = CFBridgingRetain(service).also { retained += it }
            val accountRef = CFBridgingRetain(account).also { retained += it }
            val dataRef = CFBridgingRetain(data).also { retained += it }
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, serviceRef)
            CFDictionaryAddValue(query, kSecAttrAccount, accountRef)
            CFDictionaryAddValue(query, kSecValueData, dataRef)
            SecItemAdd(query, null)
        } finally {
            if (query != null) CFRelease(query)
            retained.forEach { if (it != null) CFRelease(it) }
        }
    }

    private fun readKeychainValue(account: String): String? = memScoped {
        val retained = mutableListOf<CFTypeRef?>()
        val query = CFDictionaryCreateMutable(null, 5, null, null)
        try {
            val serviceRef = CFBridgingRetain(service).also { retained += it }
            val accountRef = CFBridgingRetain(account).also { retained += it }
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, serviceRef)
            CFDictionaryAddValue(query, kSecAttrAccount, accountRef)
            CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
            CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)

            val result = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query, result.ptr)
            if (status != errSecSuccess) return@memScoped null
            val data = CFBridgingRelease(result.value) as? NSData ?: return@memScoped null
            NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
        } finally {
            if (query != null) CFRelease(query)
            retained.forEach { if (it != null) CFRelease(it) }
        }
    }

    private fun deleteKeychainValue(account: String) {
        val retained = mutableListOf<CFTypeRef?>()
        val query = CFDictionaryCreateMutable(null, 3, null, null)
        try {
            val serviceRef = CFBridgingRetain(service).also { retained += it }
            val accountRef = CFBridgingRetain(account).also { retained += it }
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, serviceRef)
            CFDictionaryAddValue(query, kSecAttrAccount, accountRef)
            SecItemDelete(query)
        } finally {
            if (query != null) CFRelease(query)
            retained.forEach { if (it != null) CFRelease(it) }
        }
    }
}

actual fun createPersistentSecureStorage(): SecureStorage = IosKeychainSecureStorage()
