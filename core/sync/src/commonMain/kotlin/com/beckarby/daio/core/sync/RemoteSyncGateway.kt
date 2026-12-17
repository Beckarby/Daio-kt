package com.beckarby.daio.core.sync

import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.network.DaioApiClient
import com.beckarby.daio.core.network.dto.SyncPayloadDto
import com.beckarby.daio.core.network.dto.SyncResponseDto
import com.beckarby.daio.core.platform.SecureStorage

/**
 * Coordinates batch Push + Pull synchronization with `daio-back` (`POST /api/v1/sync`).
 */
interface RemoteSyncGateway {
    suspend fun isRemoteSessionActive(): Boolean
    suspend fun sync(payload: SyncPayloadDto): AppResult<SyncResponseDto>
}

class HttpRemoteSyncGateway(
    private val apiClient: DaioApiClient,
    private val secureStorage: SecureStorage,
) : RemoteSyncGateway {

    override suspend fun isRemoteSessionActive(): Boolean {
        val token = secureStorage.getToken() ?: return false
        return token.isNotBlank() &&
            token != "daio-offline-session" &&
            !token.startsWith("daio-token-")
    }

    override suspend fun sync(payload: SyncPayloadDto): AppResult<SyncResponseDto> =
        apiClient.sync(payload)
}
