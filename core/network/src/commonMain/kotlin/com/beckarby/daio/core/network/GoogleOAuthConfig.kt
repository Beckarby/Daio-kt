package com.beckarby.daio.core.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GoogleOAuthCallbackEvent(
    val code: String? = null,
    val error: String? = null,
)

object GoogleOAuthDeepLinkBus {
    private val _pending = MutableStateFlow<GoogleOAuthCallbackEvent?>(null)
    val pending: StateFlow<GoogleOAuthCallbackEvent?> = _pending.asStateFlow()

    fun deliverUri(uri: String): Boolean {
        val trimmed = uri.trim()
        if (!trimmed.startsWith("daio://oauth/google", ignoreCase = true)) return false
        val code = GoogleOAuthConfig.extractAuthCode(trimmed)
        val error = if (code == null) {
            GoogleOAuthConfig.extractQueryParam(trimmed, "error") ?: "missing_code"
        } else {
            null
        }
        _pending.value = GoogleOAuthCallbackEvent(code = code, error = error)
        return true
    }

    fun consume() {
        _pending.value = null
    }
}

/**
 * OAuth 2.0 configuration for connecting Google Calendar through `daio-back`.
 */
object GoogleOAuthConfig {
    const val CLIENT_ID: String =
        "1078256736772-g9p5frhf1dsbc67epthbhann4su8ubt6.apps.googleusercontent.com"
    const val REDIRECT_URI: String =
        "https://arisness.cuttlefish-anoles.ts.net/api/v1/auth/integrations/google/callback"
    const val CALENDAR_SCOPE: String = "https://www.googleapis.com/auth/calendar.events"

    fun buildAuthorizationUrl(
        clientId: String = CLIENT_ID,
        redirectUri: String = REDIRECT_URI,
        scope: String = CALENDAR_SCOPE,
    ): String {
        val params = listOf(
            "client_id" to clientId,
            "redirect_uri" to redirectUri,
            "response_type" to "code",
            "scope" to scope,
            "access_type" to "offline",
            "prompt" to "consent",
        ).joinToString("&") { (k, v) -> "$k=${percentEncode(v)}" }
        return "https://accounts.google.com/o/oauth2/v2/auth?$params"
    }

    /**
     * Extracts the OAuth authorization code from either a full redirect URL
     * (e.g. `https://arisness.cuttlefish-anoles.ts.net/api/v1/auth/integrations/google/callback?code=4/0A...`
     * or `daio://oauth/google?code=4/0A...`) or a raw code string.
     */
    fun extractAuthCode(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null

        val codeParam = extractQueryParam(trimmed, "code")
        if (!codeParam.isNullOrBlank()) return codeParam

        if (trimmed.contains("://") || trimmed.contains("?")) {
            return null
        }
        return percentDecode(trimmed).ifBlank { null }
    }

    fun extractQueryParam(rawUrl: String, key: String): String? {
        val queryPart = rawUrl.substringAfter('?', missingDelimiterValue = "")
        if (queryPart.isBlank()) return null
        return queryPart
            .split('&')
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null else pair.substring(0, idx) to pair.substring(idx + 1)
            }
            .firstOrNull { (k, _) -> k == key }
            ?.second
            ?.substringBefore('#')
            ?.let(::percentDecode)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
    }

    private fun percentEncode(value: String): String = buildString(value.length) {
        value.encodeToByteArray().forEach { byte ->
            val c = byte.toInt() and 0xFF
            val isUnreserved = (c in 'a'.code..'z'.code) ||
                (c in 'A'.code..'Z'.code) ||
                (c in '0'.code..'9'.code) ||
                c == '-'.code || c == '_'.code || c == '.'.code || c == '~'.code
            if (isUnreserved) {
                append(c.toChar())
            } else {
                append('%')
                append(HEX_CHARS[(c ushr 4) and 0x0F])
                append(HEX_CHARS[c and 0x0F])
            }
        }
    }

    private fun percentDecode(value: String): String {
        val bytes = ArrayList<Byte>(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '%' && i + 2 < value.length) {
                val hi = value[i + 1].digitToIntOrNull(16)
                val lo = value[i + 2].digitToIntOrNull(16)
                if (hi != null && lo != null) {
                    bytes.add(((hi shl 4) or lo).toByte())
                    i += 3
                    continue
                }
            } else if (ch == '+') {
                bytes.add(' '.code.toByte())
                i++
                continue
            }
            ch.toString().encodeToByteArray().forEach { bytes.add(it) }
            i++
        }
        return bytes.toByteArray().decodeToString()
    }

    private const val HEX_CHARS = "0123456789ABCDEF"
}
