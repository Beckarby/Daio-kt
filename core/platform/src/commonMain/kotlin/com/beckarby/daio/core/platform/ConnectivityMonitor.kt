package com.beckarby.daio.core.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Exposes current network connectivity state across platforms.
 */
interface ConnectivityMonitor {
    val isOnline: StateFlow<Boolean>
}

class MutableConnectivityMonitor(initialOnline: Boolean = true) : ConnectivityMonitor {
    private val _isOnline = MutableStateFlow(initialOnline)
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    fun setOnline(online: Boolean) {
        _isOnline.value = online
    }
}

expect fun createPlatformConnectivityMonitor(): ConnectivityMonitor
