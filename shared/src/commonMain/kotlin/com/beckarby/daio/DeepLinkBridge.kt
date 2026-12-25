package com.beckarby.daio

import com.beckarby.daio.core.network.GoogleOAuthDeepLinkBus

/**
 * Entry point for Android MainActivity and iOS SwiftUI `.onOpenURL` to forward `daio://` deep links.
 */
fun handleIncomingDeepLink(uri: String): Boolean =
    GoogleOAuthDeepLinkBus.deliverUri(uri)
