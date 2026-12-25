package com.beckarby.daio.core.network

import com.beckarby.daio.core.platform.SecureStorage
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.plugin
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.serialization.json.Json

expect fun createPlatformHttpClientEngine(): HttpClientEngine

data class DaioNetworkConfig(
    val baseUrl: String = "https://arisness.cuttlefish-anoles.ts.net/api/v1/",
)

class SessionExpiryBus {
    private val _events = Channel<Unit>(Channel.BUFFERED)
    val events: Flow<Unit> = _events.receiveAsFlow()

    internal fun notifyExpired() {
        _events.trySend(Unit)
    }
}

private fun isLocalOnlyToken(token: String?): Boolean =
    token == "daio-offline-session" || token?.startsWith("daio-token-") == true

fun createDaioHttpClient(
    secureStorage: SecureStorage,
    sessionExpiryBus: SessionExpiryBus,
    config: DaioNetworkConfig = DaioNetworkConfig(),
    engine: HttpClientEngine = createPlatformHttpClientEngine(),
): HttpClient {
    val client = HttpClient(engine) {
        install(HttpTimeout) {
            connectTimeoutMillis = 3_000
            requestTimeoutMillis = 10_000
            socketTimeoutMillis = 10_000
        }
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    encodeDefaults = true
                },
            )
        }
        defaultRequest {
            val normalizedBase = if (config.baseUrl.endsWith('/')) config.baseUrl else "${config.baseUrl}/"
            url(normalizedBase)
        }
        HttpResponseValidator {
            validateResponse { response ->
                if (response.status == HttpStatusCode.Unauthorized) {
                    val currentToken = secureStorage.getToken()
                    if (!currentToken.isNullOrBlank() && !isLocalOnlyToken(currentToken)) {
                        secureStorage.clearToken()
                        sessionExpiryBus.notifyExpired()
                    }
                }
            }
        }
    }

    client.plugin(HttpSend).intercept { request ->
        val token = secureStorage.getToken()
        if (!token.isNullOrBlank() && !isLocalOnlyToken(token) && !request.headers.contains(HttpHeaders.Authorization)) {
            request.headers.append(HttpHeaders.Authorization, "Bearer $token")
        }
        execute(request)
    }

    return client
}
