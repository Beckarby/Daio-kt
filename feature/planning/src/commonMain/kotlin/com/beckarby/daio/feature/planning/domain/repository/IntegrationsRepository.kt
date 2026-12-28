package com.beckarby.daio.feature.planning.domain.repository

import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.feature.planning.domain.model.GoogleIntegrationState
import com.beckarby.daio.feature.planning.domain.model.NotificationItem
import com.beckarby.daio.feature.planning.domain.model.PlanningLabel
import com.beckarby.daio.feature.planning.domain.model.SearchHit
import kotlinx.coroutines.flow.Flow

interface IntegrationsRepository {
    fun observeLabels(userId: String): Flow<List<PlanningLabel>>
    fun observeNotifications(userId: String): Flow<List<NotificationItem>>
    fun observeGoogleIntegration(userId: String): Flow<GoogleIntegrationState>

    suspend fun searchUnified(userId: String, query: String): List<SearchHit>

    suspend fun createLabel(userId: String, name: String, colorHex: String): AppResult<String>
    suspend fun deleteLabel(userId: String, labelId: String): AppResult<Unit>

    suspend fun scheduleLocalReminder(
        userId: String,
        reminderId: String?,
        title: String,
        body: String,
        triggerAtMillis: Long,
        relatedId: String? = null,
    ): AppResult<String>

    suspend fun markNotificationRead(notificationId: String): AppResult<Unit>
    suspend fun markAllNotificationsRead(userId: String): AppResult<Unit>
    suspend fun deleteNotification(userId: String, notificationId: String): AppResult<Unit>

    suspend fun connectGoogleCalendar(
        userId: String,
        authCode: String,
        redirectUri: String? = null,
    ): AppResult<GoogleIntegrationState>
    suspend fun disconnectGoogleCalendar(userId: String): AppResult<Unit>
    suspend fun registerPushToken(userId: String, token: String): AppResult<Unit>
}
