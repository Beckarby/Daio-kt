package com.beckarby.daio.core.network

import com.beckarby.daio.core.platform.InMemorySecureStorage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DaioHttpClientTest {
    @Test
    fun injectsBearerTokenAndClearsSessionOn401() = runBlocking {
        val storage = InMemorySecureStorage(initialToken = "secret-token")
        val bus = SessionExpiryBus()
        var capturedAuthHeader: String? = null

        val mockEngine = MockEngine { request ->
            capturedAuthHeader = request.headers[HttpHeaders.Authorization]
            respond(
                content = "",
                status = HttpStatusCode.Unauthorized,
            )
        }

        val client = createDaioHttpClient(
            secureStorage = storage,
            sessionExpiryBus = bus,
            engine = mockEngine,
        )

        client.get("/teachers")
        client.close()

        assertEquals("Bearer secret-token", capturedAuthHeader)
        assertNull(storage.getToken())
        assertEquals(Unit, bus.events.first())
    }

    @Test
    fun offlineSessionTokenIsNotSentAndNotClearedOn401() = runBlocking {
        val storage = InMemorySecureStorage(initialToken = "daio-offline-session")
        val bus = SessionExpiryBus()
        var capturedAuthHeader: String? = "initial"

        val mockEngine = MockEngine { request ->
            capturedAuthHeader = request.headers[HttpHeaders.Authorization]
            respond(
                content = "",
                status = HttpStatusCode.Unauthorized,
            )
        }

        val client = createDaioHttpClient(
            secureStorage = storage,
            sessionExpiryBus = bus,
            engine = mockEngine,
        )

        client.get("/auth/me")
        client.close()

        assertNull(capturedAuthHeader)
        assertEquals("daio-offline-session", storage.getToken())
    }
}
