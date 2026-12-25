package com.beckarby.daio.core.platform

actual fun createPlatformConnectivityMonitor(): ConnectivityMonitor =
    MutableConnectivityMonitor(initialOnline = true)
