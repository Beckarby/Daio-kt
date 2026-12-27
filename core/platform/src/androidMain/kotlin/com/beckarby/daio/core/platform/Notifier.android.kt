package com.beckarby.daio.core.platform

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val CHANNEL_ID = "daio_reminders"
private const val CHANNEL_NAME = "Recordatorios de Daio"
private const val EXTRA_ID = "daio_notification_id"
private const val EXTRA_TITLE = "daio_notification_title"
private const val EXTRA_BODY = "daio_notification_body"
private const val EXTRA_DEEP_LINK = "daio_notification_deep_link"

/**
 * Activity bridge so Android 13+ POST_NOTIFICATIONS runtime permission can be requested safely.
 */
object AndroidNotificationBridge {
    private var owner: Any? = null
    private var requestPermissionLauncher: (() -> Unit)? = null
    private var pendingPermission: CompletableDeferred<Boolean>? = null

    fun register(
        owner: Any,
        requestPermissionLauncher: () -> Unit,
    ) {
        this.owner = owner
        this.requestPermissionLauncher = requestPermissionLauncher
    }

    fun unregister(owner: Any) {
        if (this.owner === owner) {
            this.owner = null
            this.requestPermissionLauncher = null
            pendingPermission?.complete(false)
            pendingPermission = null
        }
    }

    fun deliverPermissionResult(granted: Boolean) {
        pendingPermission?.complete(granted)
        pendingPermission = null
    }

    internal suspend fun requestPostNotifications(): Boolean {
        val launcher = requestPermissionLauncher ?: return false
        pendingPermission?.cancel()
        val deferred = CompletableDeferred<Boolean>()
        pendingPermission = deferred
        launcher()
        return runCatching { deferred.await() }.getOrDefault(false)
    }
}

class ReminderNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(EXTRA_ID) ?: return
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Daio" }
        val body = intent.getStringExtra(EXTRA_BODY).orEmpty()
        val deepLinkUri = intent.getStringExtra(EXTRA_DEEP_LINK)
        postLocalNotification(context, id, title, body, deepLinkUri)
    }
}

private fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alertas locales de tareas, eventos y evaluaciones"
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }
}

private fun postLocalNotification(
    context: Context,
    id: String,
    title: String,
    body: String,
    deepLinkUri: String? = null,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }
    ensureNotificationChannel(context)
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

    val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        if (!deepLinkUri.isNullOrBlank()) {
            action = Intent.ACTION_VIEW
            data = Uri.parse(deepLinkUri)
        }
    }
    val contentIntent = launchIntent?.let {
        PendingIntent.getActivity(
            context,
            id.hashCode(),
            it,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    val iconRes = context.applicationInfo.icon.takeIf { it != 0 } ?: android.R.drawable.ic_dialog_info
    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Notification.Builder(context, CHANNEL_ID)
    } else {
        @Suppress("DEPRECATION")
        Notification.Builder(context)
    }

    val notification = builder
        .setSmallIcon(iconRes)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(Notification.BigTextStyle().bigText(body))
        .setAutoCancel(true)
        .apply {
            if (contentIntent != null) {
                setContentIntent(contentIntent)
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                @Suppress("DEPRECATION")
                setPriority(Notification.PRIORITY_HIGH)
            }
        }
        .build()

    manager.notify(id.hashCode(), notification)
}

private class AndroidNotifier : Notifier {
    private val _permission = MutableStateFlow(currentPermissionStatus())
    override val permissionStatus: Flow<NotificationPermissionStatus> = _permission.asStateFlow()

    private val scheduledIds = linkedSetOf<String>()

    private fun currentPermissionStatus(): NotificationPermissionStatus {
        val ctx = PlatformContextHolder.contextOrNull() ?: return NotificationPermissionStatus.NotDetermined
        return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            NotificationPermissionStatus.Granted
        } else if (ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            NotificationPermissionStatus.Granted
        } else {
            NotificationPermissionStatus.NotDetermined
        }
    }

    override suspend fun requestPermission(): NotificationPermissionStatus {
        val current = currentPermissionStatus()
        if (current == NotificationPermissionStatus.Granted) {
            _permission.value = NotificationPermissionStatus.Granted
            return NotificationPermissionStatus.Granted
        }
        val granted = AndroidNotificationBridge.requestPostNotifications()
        val updated = if (granted) NotificationPermissionStatus.Granted else NotificationPermissionStatus.Denied
        _permission.value = updated
        return updated
    }

    override suspend fun scheduleReminder(notification: LocalReminderNotification): Boolean {
        val ctx = PlatformContextHolder.contextOrNull() ?: return false
        if (currentPermissionStatus() != NotificationPermissionStatus.Granted) {
            if (requestPermission() != NotificationPermissionStatus.Granted) return false
        } else {
            _permission.value = NotificationPermissionStatus.Granted
        }

        ensureNotificationChannel(ctx)
        scheduledIds.add(notification.id)

        val now = System.currentTimeMillis()
        if (notification.triggerAtMillis <= now + 1_000L) {
            postLocalNotification(ctx, notification.id, notification.title, notification.body, notification.deepLinkUri)
            return true
        }

        val alarmManager = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val intent = Intent(ctx, ReminderNotificationReceiver::class.java).apply {
            putExtra(EXTRA_ID, notification.id)
            putExtra(EXTRA_TITLE, notification.title)
            putExtra(EXTRA_BODY, notification.body)
            if (!notification.deepLinkUri.isNullOrBlank()) {
                putExtra(EXTRA_DEEP_LINK, notification.deepLinkUri)
            }
        }
        val pendingIntent = PendingIntent.getBroadcast(
            ctx,
            notification.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    notification.triggerAtMillis,
                    pendingIntent,
                )
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, notification.triggerAtMillis, pendingIntent)
            }
            true
        }.getOrDefault(false)
    }

    override suspend fun cancelReminder(id: String) {
        scheduledIds.remove(id)
        val ctx = PlatformContextHolder.contextOrNull() ?: return
        val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(id.hashCode())
        val alarmManager = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(ctx, ReminderNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            ctx,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    override suspend fun scheduledReminderIds(): Set<String> = scheduledIds.toSet()
}

actual fun createPlatformNotifier(): Notifier = AndroidNotifier()
