package com.beckarby.daio.core.platform

/**
 * Creates a platform-backed persistent [SecureStorage] instance.
 */
expect fun createPersistentSecureStorage(): SecureStorage
