package com.beckarby.daio.core.platform

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

private class IosUserNotificationsNotifier : Notifier {
    private val center = UNUserNotificationCenter.currentNotificationCenter()
    private val _permission = MutableStateFlow(NotificationPermissionStatus.NotDetermined)
    override val permissionStatus: Flow<NotificationPermissionStatus> = _permission.asStateFlow()

    init {
        refreshPermissionStatus()
    }

    private fun refreshPermissionStatus() {
        center.getNotificationSettingsWithCompletionHandler { settings ->
            val mapped = when (settings?.authorizationStatus) {
                UNAuthorizationStatusAuthorized,
                UNAuthorizationStatusProvisional,
                UNAuthorizationStatusEphemeral,
                -> NotificationPermissionStatus.Granted
                UNAuthorizationStatusDenied -> NotificationPermissionStatus.Denied
                else -> NotificationPermissionStatus.NotDetermined
            }
            _permission.value = mapped
        }
    }

    override suspend fun requestPermission(): NotificationPermissionStatus =
        suspendCancellableCoroutine { cont ->
            val options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
            center.requestAuthorizationWithOptions(options) { granted, _ ->
                val status = if (granted) NotificationPermissionStatus.Granted else NotificationPermissionStatus.Denied
                _permission.value = status
                if (cont.isActive) cont.resume(status)
            }
        }

    override suspend fun scheduleReminder(notification: LocalReminderNotification): Boolean {
        if (_permission.value != NotificationPermissionStatus.Granted) return false
        val delaySeconds = (notification.triggerAtMillis / 1000.0) - NSDate().timeIntervalSince1970
        val effectiveDelay = if (delaySeconds <= 1.0) 1.0 else delaySeconds

        val content = UNMutableNotificationContent().apply {
            setTitle(notification.title)
            setBody(notification.body)
            setSound(UNNotificationSound.defaultSound())
            val deepLink = notification.deepLinkUri
            if (!deepLink.isNullOrBlank()) {
                setUserInfo(mapOf<Any?, Any?>("deepLinkUri" to deepLink))
            }
        }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
            timeInterval = effectiveDelay,
            repeats = false,
        )
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = notification.id,
            content = content,
            trigger = trigger,
        )
        return suspendCancellableCoroutine { cont ->
            center.addNotificationRequest(request) { error ->
                if (cont.isActive) cont.resume(error == null)
            }
        }
    }

    override suspend fun cancelReminder(id: String) {
        center.removePendingNotificationRequestsWithIdentifiers(listOf(id))
    }

    override suspend fun scheduledReminderIds(): Set<String> =
        suspendCancellableCoroutine { cont ->
            center.getPendingNotificationRequestsWithCompletionHandler { requests ->
                val ids = requests
                    ?.mapNotNull { (it as? UNNotificationRequest)?.identifier }
                    ?.toSet()
                    .orEmpty()
                if (cont.isActive) cont.resume(ids)
            }
        }
}

actual fun createPlatformNotifier(): Notifier = IosUserNotificationsNotifier()
