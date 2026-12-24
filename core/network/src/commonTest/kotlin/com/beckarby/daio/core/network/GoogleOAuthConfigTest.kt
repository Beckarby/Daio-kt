package com.beckarby.daio.core.network

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GoogleOAuthConfigTest {
    @Test
    fun buildAuthorizationUrlIncludesClientIdScopeAndRedirect() {
        val url = GoogleOAuthConfig.buildAuthorizationUrl()
        assertTrue(url.startsWith("https://accounts.google.com/o/oauth2/v2/auth?"))
        assertTrue(url.contains("client_id=${GoogleOAuthConfig.CLIENT_ID}"))
        assertTrue(url.contains("redirect_uri=https%3A%2F%2Farisness.cuttlefish-anoles.ts.net"))
        assertTrue(url.contains("response_type=code"))
        assertTrue(url.contains("access_type=offline"))
    }

    @Test
    fun extractAuthCodeHandlesRedirectUrlAndRawCode() {
        val fromUrl = GoogleOAuthConfig.extractAuthCode(
            "https://arisness.cuttlefish-anoles.ts.net/?code=4%2F0AanRRrt_test123&scope=https%3A%2F%2Fwww.googleapis.com%2Fauth%2Fcalendar.events",
        )
        assertEquals("4/0AanRRrt_test123", fromUrl)

        val fromRaw = GoogleOAuthConfig.extractAuthCode("  4/0AanRRrt_raw  ")
        assertEquals("4/0AanRRrt_raw", fromRaw)

        assertNull(GoogleOAuthConfig.extractAuthCode("https://arisness.cuttlefish-anoles.ts.net/?error=access_denied"))
        assertNull(GoogleOAuthConfig.extractAuthCode("   "))
    }
}
