package com.beckarby.daio.core.platform

import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

private class IosExternalBrowser : ExternalBrowser {
    override fun openUrl(url: String): Boolean {
        val nsUrl = NSURL.URLWithString(url.trim()) ?: return false
        dispatch_async(dispatch_get_main_queue()) {
            UIApplication.sharedApplication.openURL(
                nsUrl,
                options = emptyMap<Any?, Any>(),
                completionHandler = null,
            )
        }
        return true
    }
}

actual fun createPlatformExternalBrowser(): ExternalBrowser = IosExternalBrowser()
