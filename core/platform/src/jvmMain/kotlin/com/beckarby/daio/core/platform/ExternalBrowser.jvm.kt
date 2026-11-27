package com.beckarby.daio.core.platform

import java.awt.Desktop
import java.net.URI

actual fun createPlatformExternalBrowser(): ExternalBrowser = object : ExternalBrowser {
    override fun openUrl(url: String): Boolean {
        return try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI(url))
                true
            } else {
                ProcessBuilder("xdg-open", url).start()
                true
            }
        } catch (_: Throwable) {
            false
        }
    }
}
