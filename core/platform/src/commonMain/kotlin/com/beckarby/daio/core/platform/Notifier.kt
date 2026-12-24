package com.beckarby.daio.core.platform

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NotificationPermissionStatus {
    Granted,
    Denied,
    NotDetermined,
}

data class LocalReminderNotification(
    val id: String,
    val title: String,
    val body: String,
    val triggerAtMillis: Long,
)

/**
 * Platform-backed local notification scheduler (AlarmManager / WorkManager / UNUserNotificationCenter).
 * Uses reminder id as deduplication key between local and push notifications.
 */
interface Notifier {
    val permissionStatus: Flow<NotificationPermissionStatus>
    suspend fun requestPermission(): NotificationPermissionStatus
    suspend fun scheduleReminder(notification: LocalReminderNotification): Boolean
    suspend fun cancelReminder(id: String)
    suspend fun scheduledReminderIds(): Set<String>
}

class InMemoryNotifier(
    initialPermission: NotificationPermissionStatus = NotificationPermissionStatus.Granted,
) : Notifier {
    private val _permission = MutableStateFlow(initialPermission)
    override val permissionStatus: Flow<NotificationPermissionStatus> = _permission.asStateFlow()

    private val scheduled = linkedMapOf<String, LocalReminderNotification>()

    override suspend fun requestPermission(): NotificationPermissionStatus {
        _permission.value = NotificationPermissionStatus.Granted
        return NotificationPermissionStatus.Granted
    }

    override suspend fun scheduleReminder(notification: LocalReminderNotification): Boolean {
        if (_permission.value != NotificationPermissionStatus.Granted) return false
        scheduled[notification.id] = notification
        return true
    }

    override suspend fun cancelReminder(id: String) {
        scheduled.remove(id)
    }

    override suspend fun scheduledReminderIds(): Set<String> = scheduled.keys.toSet()
}

expect fun createPlatformNotifier(): Notifier
