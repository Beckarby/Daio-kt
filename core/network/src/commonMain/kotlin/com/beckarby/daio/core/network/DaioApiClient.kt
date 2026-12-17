package com.beckarby.daio.core.network

import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.platform.SecureStorage
import com.beckarby.daio.core.network.dto.AuthResponseDto
import com.beckarby.daio.core.network.dto.AuthUserDto
import com.beckarby.daio.core.network.dto.CreateLabelRequestDto
import com.beckarby.daio.core.network.dto.GoogleConnectRequestDto
import com.beckarby.daio.core.network.dto.GoogleIntegrationStatusDto
import com.beckarby.daio.core.network.dto.LabelDto
import com.beckarby.daio.core.network.dto.LoginRequestDto
import com.beckarby.daio.core.network.dto.RegisterRequestDto
import com.beckarby.daio.core.network.dto.SearchHitDto
import com.beckarby.daio.core.network.dto.SyncPayloadDto
import com.beckarby.daio.core.network.dto.SyncResponseDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess

/**
 * Typed HTTP client aligned with `daio-back` endpoints (`/api/v1/...`).
 */
class DaioApiClient(
    private val httpClient: HttpClient,
) {
    suspend fun login(username: String, password: String): AppResult<AuthResponseDto> = safeCall {
        val response = httpClient.post("auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequestDto(username = username, password = password))
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "Credenciales inválidas (${response.status.value})"))
        }
        AppResult.Success(response.body<AuthResponseDto>())
    }

    suspend fun register(
        username: String,
        password: String,
        firstName: String,
        lastName: String,
    ): AppResult<AuthResponseDto> = safeCall {
        val response = httpClient.post("auth/register") {
            contentType(ContentType.Application.Json)
            setBody(
                RegisterRequestDto(
                    username = username,
                    password = password,
                    first_name = firstName,
                    last_name = lastName,
                ),
            )
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "No se pudo registrar (${response.status.value})"))
        }
        AppResult.Success(response.body<AuthResponseDto>())
    }

    suspend fun logout(): AppResult<Unit> = safeCall {
        httpClient.post("auth/logout")
        AppResult.Success(Unit)
    }

    suspend fun getCurrentUser(): AppResult<AuthUserDto> = safeCall {
        val response = httpClient.get("auth/me")
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.body<AuthUserDto>())
    }

    suspend fun sync(payload: SyncPayloadDto): AppResult<SyncResponseDto> = safeCall {
        val response = httpClient.post("sync") {
            contentType(ContentType.Application.Json)
            setBody(payload)
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            return AppResult.Failure(AppError.Unauthorized)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Sync error ${response.status.value}"))
        }
        AppResult.Success(response.body<SyncResponseDto>())
    }

    suspend fun getGoogleIntegration(): AppResult<GoogleIntegrationStatusDto> = safeCall {
        val response = httpClient.get("auth/integrations/google")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.body<GoogleIntegrationStatusDto>())
    }

    suspend fun connectGoogleIntegration(
        authCode: String,
        redirectUri: String? = null,
    ): AppResult<GoogleIntegrationStatusDto> = safeCall {
        val response = httpClient.post("auth/integrations/google") {
            contentType(ContentType.Application.Json)
            setBody(GoogleConnectRequestDto(auth_code = authCode, redirect_uri = redirectUri))
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "No se pudo conectar Google Calendar"))
        }
        AppResult.Success(response.body<GoogleIntegrationStatusDto>())
    }

    suspend fun disconnectGoogleIntegration(): AppResult<Unit> = safeCall {
        val response = httpClient.delete("auth/integrations/google")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(Unit)
    }

    suspend fun searchUnified(query: String): AppResult<List<SearchHitDto>> = safeCall {
        val response = httpClient.get("planning/search") {
            parameter("q", query)
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.body<List<SearchHitDto>>())
    }

    suspend fun listLabels(): AppResult<List<LabelDto>> = safeCall {
        val response = httpClient.get("planning/labels")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(response.body<List<LabelDto>>())
    }

    suspend fun createLabel(name: String, colorHex: String): AppResult<LabelDto> = safeCall {
        val response = httpClient.post("planning/labels") {
            contentType(ContentType.Application.Json)
            setBody(CreateLabelRequestDto(label_name = name, label_color = colorHex))
        }
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Validation(message = "No se pudo crear etiqueta"))
        }
        AppResult.Success(response.body<LabelDto>())
    }

    suspend fun deleteLabel(labelId: String): AppResult<Unit> = safeCall {
        val response = httpClient.delete("planning/labels/$labelId")
        if (!response.status.isSuccess()) {
            return AppResult.Failure(AppError.Unknown("Error ${response.status.value}"))
        }
        AppResult.Success(Unit)
    }

    private inline fun <T> safeCall(block: () -> AppResult<T>): AppResult<T> =
        try {
            block()
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Network(t.message))
        }
}

fun createDaioApiClient(
    secureStorage: SecureStorage,
    sessionExpiryBus: SessionExpiryBus,
    config: DaioNetworkConfig = DaioNetworkConfig(),
): DaioApiClient = DaioApiClient(
    createDaioHttpClient(
        secureStorage = secureStorage,
        sessionExpiryBus = sessionExpiryBus,
        config = config,
    ),
)
