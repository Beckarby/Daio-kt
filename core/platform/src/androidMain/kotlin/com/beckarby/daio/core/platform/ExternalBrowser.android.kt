package com.beckarby.daio.core.platform

import android.content.Intent
import android.net.Uri

actual fun createPlatformExternalBrowser(): ExternalBrowser = object : ExternalBrowser {
    override fun openUrl(url: String): Boolean {
        val ctx = PlatformContextHolder.contextOrNull() ?: return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
