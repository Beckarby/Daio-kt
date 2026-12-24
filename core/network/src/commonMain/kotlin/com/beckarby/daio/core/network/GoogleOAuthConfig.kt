package com.beckarby.daio.core.network

/**
 * OAuth 2.0 configuration for connecting Google Calendar through `daio-back`.
 */
object GoogleOAuthConfig {
    const val CLIENT_ID: String =
        "1078256736772-g9p5frhf1dsbc67epthbhann4su8ubt6.apps.googleusercontent.com"
    const val REDIRECT_URI: String = "https://arisness.cuttlefish-anoles.ts.net"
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
     * (e.g. `https://arisness.cuttlefish-anoles.ts.net/?code=4/0A...&scope=...`) or a raw code string.
     */
    fun extractAuthCode(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null

        val queryPart = trimmed.substringAfter('?', missingDelimiterValue = "")
        if (queryPart.isNotBlank()) {
            val codeParam = queryPart
                .split('&')
                .mapNotNull { pair ->
                    val idx = pair.indexOf('=')
                    if (idx <= 0) null else pair.substring(0, idx) to pair.substring(idx + 1)
                }
                .firstOrNull { (key, _) -> key == "code" }
                ?.second
                ?.substringBefore('#')
                ?.let(::percentDecode)
                ?.trim()
            if (!codeParam.isNullOrBlank()) return codeParam
        }

        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return null
        }
        return percentDecode(trimmed).ifBlank { null }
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
