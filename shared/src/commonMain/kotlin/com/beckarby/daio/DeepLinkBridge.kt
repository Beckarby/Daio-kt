package com.beckarby.daio

import com.beckarby.daio.core.network.GoogleOAuthDeepLinkBus
import com.beckarby.daio.core.platform.NotificationDeepLinkBus

/**
 * Entry point for Android MainActivity and iOS SwiftUI `.onOpenURL` / notification taps
 * to forward `daio://` deep links.
 */
fun handleIncomingDeepLink(uri: String): Boolean =
    GoogleOAuthDeepLinkBus.deliverUri(uri) || NotificationDeepLinkBus.deliverUri(uri)
