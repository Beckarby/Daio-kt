package com.beckarby.daio.core.sync

import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.network.dto.TeacherSyncDto
import com.beckarby.daio.core.platform.ConnectivityMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Minimal offline-first sync engine coordinating local SQLite changes with remote gateways.
 */
class SyncEngine(
    private val database: DaioDatabase,
    private val teacherGateway: TeacherSyncGateway,
    private val connectivityMonitor: ConnectivityMonitor,
    private val clock: DaioClock,
) {
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Synced)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    private var lastSyncedAtMillis: Long = 0L

    fun refreshPendingStatus(userId: String) {
        val pendingCount = database.teacherQueries.selectPendingSync(userId).executeAsList().size
        _status.value = when {
            !connectivityMonitor.isOnline.value -> SyncStatus.Offline
            pendingCount > 0 -> SyncStatus.Pending(pendingCount)
            else -> SyncStatus.Synced
        }
    }

    suspend fun syncNow(userId: String) {
        val pendingRows = database.teacherQueries.selectPendingSync(userId).executeAsList()
        if (!connectivityMonitor.isOnline.value) {
            _status.value = if (pendingRows.isNotEmpty()) {
                SyncStatus.Pending(pendingRows.size)
            } else {
                SyncStatus.Offline
            }
            return
        }

        _status.value = SyncStatus.Syncing
        try {
            if (pendingRows.isNotEmpty()) {
                val payload = pendingRows.map { row ->
                    TeacherSyncDto(
                        id = row.id,
                        name = row.name,
                        email = row.email,
                        updatedAt = row.updated_at,
                        deletedAt = row.deleted_at,
                    )
                }
                teacherGateway.pushTeachers(userId, payload)
                database.transaction {
                    payload.forEach { dto ->
                        database.teacherQueries.markSynced(id = dto.id, updated_at = dto.updatedAt)
                    }
                }
            }

            val remoteUpdates = teacherGateway.pullTeachers(userId, lastSyncedAtMillis)
            if (remoteUpdates.isNotEmpty()) {
                database.transaction {
                    remoteUpdates.forEach { dto ->
                        database.teacherQueries.upsertFromServer(
                            id = dto.id,
                            user_id = userId,
                            name = dto.name,
                            email = dto.email,
                            updated_at = dto.updatedAt,
                            deleted_at = dto.deletedAt,
                        )
                    }
                }
            }

            lastSyncedAtMillis = clock.nowMillis()
            val remaining = database.teacherQueries.selectPendingSync(userId).executeAsList().size
            _status.value = if (remaining > 0) SyncStatus.Pending(remaining) else SyncStatus.Synced
        } catch (t: Throwable) {
            _status.value = SyncStatus.Error(t.message ?: "Error de sincronización")
        }
    }
}
