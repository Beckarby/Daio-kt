package com.beckarby.daio.core.platform

/**
 * Opens an external URL in the system browser (Custom Tabs / ASWebAuthenticationSession / Desktop).
 */
interface ExternalBrowser {
    fun openUrl(url: String): Boolean
}

class NoOpExternalBrowser : ExternalBrowser {
    var lastOpenedUrl: String? = null
        private set

    override fun openUrl(url: String): Boolean {
        lastOpenedUrl = url
        return true
    }
}

expect fun createPlatformExternalBrowser(): ExternalBrowser
