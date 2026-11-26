package com.beckarby.daio.core.network

import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.platform.InMemorySecureStorage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DaioApiClientTest {
    @Test
    fun parsesDaioBackLoginAndUnifiedSearchPayloads() {
        runBlocking {
            val mockEngine = MockEngine { request ->
                when (request.url.encodedPath) {
                    "/api/v1/auth/login" -> respond(
                        content = """{"token":"tok-123","user":{"users_id":"u-1","users_username":"beck","users_first_name":"Beck","users_last_name":"Arby"}}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                    "/api/v1/planning/search" -> respond(
                        content = """[{"kind":"subject","id":"s-1","title":"Cálculo II"}]""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                    else -> respond("Not found", HttpStatusCode.NotFound)
                }
            }
            val client = createDaioHttpClient(
                secureStorage = InMemorySecureStorage(),
                sessionExpiryBus = SessionExpiryBus(),
                config = DaioNetworkConfig(baseUrl = "http://localhost:9080/api/v1/"),
                engine = mockEngine,
            )
            val api = DaioApiClient(client)

            val login = api.login("beck", "secret123")
            assertTrue(login is AppResult.Success)
            assertEquals("tok-123", login.value.token)
            assertEquals("Beck", login.value.user.users_first_name)

            val search = api.searchUnified("Cálculo")
            assertTrue(search is AppResult.Success)
            assertEquals("subject", search.value.first().kind)
            assertEquals("Cálculo II", search.value.first().title)
        }
    }
}
