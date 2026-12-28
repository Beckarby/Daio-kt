package com.beckarby.daio.feature.planning.presentation

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.platform.NotificationPermissionStatus
import com.beckarby.daio.core.platform.Notifier
import com.beckarby.daio.feature.planning.domain.model.GoogleIntegrationState
import com.beckarby.daio.feature.planning.domain.model.NotificationItem
import com.beckarby.daio.feature.planning.domain.repository.IntegrationsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ShareOfferUi(
    val offerId: String,
    val domain: String,
    val resourceType: String,
    val title: String,
    val fromUsername: String,
    val createdAt: String? = null,
) {
    val typeLabel: String
        get() = when {
            resourceType.equals("document", ignoreCase = true) -> "Documento"
            resourceType.equals("task", ignoreCase = true) -> "Tarea"
            resourceType.equals("event", ignoreCase = true) -> "Evento"
            domain.equals("planning", ignoreCase = true) -> "Tarea"
            else -> "Materia"
        }
}

@Immutable
data class NotificationsUiState(
    val notifications: List<NotificationItem> = emptyList(),
    val unreadCount: Int = 0,
    val permissionStatus: NotificationPermissionStatus = NotificationPermissionStatus.NotDetermined,
    val googleIntegration: GoogleIntegrationState = GoogleIntegrationState(),
)

class NotificationsViewModel(
    private val userId: String,
    private val repository: IntegrationsRepository,
    private val notifier: Notifier,
    private val clock: DaioClock,
) : ViewModel() {

    val uiState: StateFlow<NotificationsUiState> = combine(
        repository.observeNotifications(userId),
        notifier.permissionStatus,
        repository.observeGoogleIntegration(userId),
    ) { items, permission, google ->
        NotificationsUiState(
            notifications = items,
            unreadCount = items.count { !it.isRead },
            permissionStatus = permission,
            googleIntegration = google,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotificationsUiState(),
    )

    fun requestNotificationPermission() {
        viewModelScope.launch {
            notifier.requestPermission()
        }
    }

    fun registerPushToken(token: String) {
        viewModelScope.launch {
            repository.registerPushToken(userId, token)
        }
    }

    fun scheduleQuickOfflineReminder(title: String, body: String) {
        viewModelScope.launch {
            val triggerAt = clock.nowMillis()
            repository.scheduleLocalReminder(
                userId = userId,
                reminderId = null,
                title = title,
                body = body,
                triggerAtMillis = triggerAt,
            )
        }
    }

    fun markRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead(userId)
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            repository.deleteNotification(userId, id)
        }
    }
}
