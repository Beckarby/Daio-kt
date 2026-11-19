package com.beckarby.daio.core.sync

/**
 * Synchronization state exposed to the UI.
 */
sealed interface SyncStatus {
    data object Synced : SyncStatus
    data object Syncing : SyncStatus
    data class Pending(val count: Int) : SyncStatus
    data object Offline : SyncStatus
    data class Error(val message: String) : SyncStatus
}
