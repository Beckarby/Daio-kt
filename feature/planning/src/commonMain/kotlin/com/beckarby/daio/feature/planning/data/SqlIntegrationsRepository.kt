package com.beckarby.daio.feature.planning.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.IdGenerator
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.network.DaioApiClient
import com.beckarby.daio.core.network.dto.CreateReminderRequestDto
import com.beckarby.daio.core.platform.LocalReminderNotification
import com.beckarby.daio.core.platform.NotificationPermissionStatus
import com.beckarby.daio.core.platform.Notifier
import com.beckarby.daio.core.sync.SyncEngine
import com.beckarby.daio.feature.planning.domain.model.GoogleIntegrationState
import com.beckarby.daio.feature.planning.domain.model.NotificationItem
import com.beckarby.daio.feature.planning.domain.model.NotificationKind
import com.beckarby.daio.feature.planning.domain.model.PlanningLabel
import com.beckarby.daio.feature.planning.domain.model.SearchHit
import com.beckarby.daio.feature.planning.domain.model.SearchHitKind
import com.beckarby.daio.feature.planning.domain.repository.IntegrationsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlIntegrationsRepository(
    private val database: DaioDatabase,
    private val idGenerator: IdGenerator,
    private val clock: DaioClock,
    private val notifier: Notifier,
    private val syncEngine: SyncEngine? = null,
    private val apiClient: DaioApiClient? = null,
) : IntegrationsRepository {

    override fun observeLabels(userId: String): Flow<List<PlanningLabel>> =
        database.integrationsQueries.selectActiveLabelsByUser(userId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { PlanningLabel(it.id, it.label_name, it.label_color) }
            }

    override fun observeNotifications(userId: String): Flow<List<NotificationItem>> =
        database.integrationsQueries.selectNotificationsByUser(userId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map {
                    NotificationItem(
                        id = it.id,
                        title = it.title,
                        body = it.body,
                        kind = NotificationKind.fromStorage(it.kind),
                        relatedId = it.related_id,
                        isRead = it.is_read != 0L,
                        scheduledAtMillis = it.scheduled_at,
                        createdAtMillis = it.created_at,
                    )
                }
            }

    override fun observeGoogleIntegration(userId: String): Flow<GoogleIntegrationState> =
        database.integrationsQueries.selectGoogleIntegration(userId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                val row = rows.firstOrNull()
                if (row == null) {
                    GoogleIntegrationState()
                } else {
                    GoogleIntegrationState(
                        connected = row.connected != 0L,
                        provider = row.provider,
                        scope = row.scope,
                        pushToken = row.push_token,
                        updatedAtMillis = row.updated_at,
                    )
                }
            }

    suspend fun syncRemoteIntegrations(userId: String) {
        if (userId == "local-user") return
        val client = apiClient ?: return
        withContext(Dispatchers.Default) {
            when (val labelsResult = client.listLabels()) {
                is AppResult.Success -> {
                    val now = clock.nowMillis()
                    database.transaction {
                        labelsResult.value.forEach { label ->
                            database.integrationsQueries.upsertLabelFromServer(
                                id = label.label_id,
                                user_id = userId,
                                label_name = label.label_name,
                                label_color = label.label_color,
                                updated_at = now,
                                deleted_at = null,
                            )
                        }
                    }
                }
                is AppResult.Failure -> Unit
            }
            when (val googleResult = client.getGoogleIntegration()) {
                is AppResult.Success -> {
                    val current = observeGoogleIntegration(userId).first()
                    val g = googleResult.value
                    database.integrationsQueries.upsertGoogleIntegration(
                        user_id = userId,
                        connected = if (g.connected) 1L else 0L,
                        provider = g.provider,
                        scope = g.scope,
                        push_token = current.pushToken,
                        updated_at = clock.nowMillis(),
                    )
                }
                is AppResult.Failure -> Unit
            }
            when (val remindersResult = client.listReminders()) {
                is AppResult.Success -> {
                    val now = clock.nowMillis()
                    database.transaction {
                        remindersResult.value.forEach { item ->
                            val firstDate = item.dates.firstOrNull()?.let {
                                it.reminder_date_date ?: it.reminder_date_at ?: it.date
                            }
                            database.integrationsQueries.upsertNotification(
                                id = item.reminder.reminder_id,
                                user_id = userId,
                                title = item.reminder.reminder_title,
                                body = firstDate?.let { "Programado: $it" } ?: "Recordatorio sincronizado",
                                kind = NotificationKind.Reminder.name,
                                related_id = item.reminder.fk_task_id ?: item.reminder.fk_event_id,
                                is_read = 0L,
                                scheduled_at = now,
                                created_at = now,
                            )
                        }
                    }
                }
                is AppResult.Failure -> Unit
            }
        }
    }

    override suspend fun searchUnified(userId: String, query: String): List<SearchHit> =
        withContext(Dispatchers.Default) {
            searchUnifiedInternal(userId, query)
        }

    private suspend fun searchUnifiedInternal(userId: String, query: String): List<SearchHit> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return emptyList()
        val remote = if (userId != "local-user") apiClient?.searchUnified(trimmed) else null
        if (remote is AppResult.Success && remote.value.isNotEmpty()) {
            return remote.value.map {
                SearchHit(
                    kind = SearchHitKind.fromStorage(it.kind),
                    id = it.id,
                    title = it.title,
                )
            }
        }
        val pattern = "%$trimmed%"
        return database.integrationsQueries.searchUnifiedOffline(
            user_id = userId,
            title = pattern,
            user_id_ = userId,
            title_ = pattern,
            user_id__ = userId,
            name = pattern,
            code = pattern,
            user_id___ = userId,
            title__ = pattern,
            file_name = pattern,
        ).executeAsList().map { row ->
            SearchHit(
                kind = SearchHitKind.fromStorage(row.kind),
                id = row.id,
                title = row.title,
            )
        }
    }

    override suspend fun createLabel(userId: String, name: String, colorHex: String): AppResult<String> =
        withContext(Dispatchers.Default) {
            createLabelInternal(userId, name, colorHex)
        }

    private suspend fun createLabelInternal(userId: String, name: String, colorHex: String): AppResult<String> {
        val trimmedName = name.trim()
        val trimmedColor = colorHex.trim().ifBlank { "#059669" }
        if (trimmedName.isBlank()) {
            return AppResult.Failure(AppError.Validation(message = "Ingresa un nombre de etiqueta"))
        }
        val remote = if (userId != "local-user") apiClient?.createLabel(trimmedName, trimmedColor) else null
        val now = clock.nowMillis()
        val id = if (remote is AppResult.Success) {
            val remoteId = remote.value.label_id
            database.integrationsQueries.upsertLabelFromServer(
                id = remoteId,
                user_id = userId,
                label_name = trimmedName,
                label_color = trimmedColor,
                updated_at = now,
                deleted_at = null,
            )
            remoteId
        } else {
            val localId = idGenerator.nextId()
            database.integrationsQueries.upsertLabelLocal(
                id = localId,
                user_id = userId,
                label_name = trimmedName,
                label_color = trimmedColor,
                updated_at = now,
            )
            localId
        }
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(id)
    }

    override suspend fun deleteLabel(userId: String, labelId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            val remote = if (userId != "local-user") apiClient?.deleteLabel(labelId) else null
            val now = clock.nowMillis()
            database.integrationsQueries.softDeleteLabel(now, now, labelId)
            if (remote is AppResult.Success) {
                database.integrationsQueries.markLabelSynced(labelId, now)
            }
            syncEngine?.refreshPendingStatus(userId)
            AppResult.Success(Unit)
        }

    override suspend fun scheduleLocalReminder(
        userId: String,
        reminderId: String?,
        title: String,
        body: String,
        triggerAtMillis: Long,
        relatedId: String?,
    ): AppResult<String> = withContext(Dispatchers.Default) {
        scheduleLocalReminderInternal(userId, reminderId, title, body, triggerAtMillis, relatedId)
    }

    private suspend fun scheduleLocalReminderInternal(
        userId: String,
        reminderId: String?,
        title: String,
        body: String,
        triggerAtMillis: Long,
        relatedId: String?,
    ): AppResult<String> {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isBlank()) {
            return AppResult.Failure(AppError.Validation(message = "Ingresa el título del recordatorio"))
        }

        val permission = notifier.requestPermission()
        if (permission != NotificationPermissionStatus.Granted) {
            return AppResult.Failure(AppError.Validation(message = "Permiso de notificaciones denegado"))
        }

        val id = reminderId ?: idGenerator.nextId()
        val now = clock.nowMillis()
        notifier.scheduleReminder(
            LocalReminderNotification(
                id = id,
                title = trimmedTitle,
                body = body.trim(),
                triggerAtMillis = triggerAtMillis,
            ),
        )
        database.integrationsQueries.upsertNotification(
            id = id,
            user_id = userId,
            title = trimmedTitle,
            body = body.trim(),
            kind = NotificationKind.Reminder.name,
            related_id = relatedId,
            is_read = 0L,
            scheduled_at = triggerAtMillis,
            created_at = now,
        )
        if (userId != "local-user" && !relatedId.isNullOrBlank()) {
            val isEvent = database.eventQueries.selectEventById(relatedId).executeAsOneOrNull() != null
            apiClient?.createReminder(
                CreateReminderRequestDto(
                    reminder_title = trimmedTitle,
                    fk_task_id = if (isEvent) null else relatedId,
                    fk_event_id = if (isEvent) relatedId else null,
                    dates = listOf(epochMillisToNaiveIso(triggerAtMillis)),
                ),
            )
        }
        return AppResult.Success(id)
    }

    private fun epochMillisToNaiveIso(millis: Long): String {
        val totalSeconds = millis.floorDiv(1_000L)
        val epochDays = totalSeconds.floorDiv(86_400L)
        val secsOfDay = totalSeconds.mod(86_400L).toInt()
        val hh = (secsOfDay / 3600).toString().padStart(2, '0')
        val mm = ((secsOfDay % 3600) / 60).toString().padStart(2, '0')
        val ss = (secsOfDay % 60).toString().padStart(2, '0')
        val z = epochDays + 719_468L
        val era = (if (z >= 0) z else z - 146_096L) / 146_097L
        val doe = z - era * 146_097L
        val yoe = (doe - doe / 1_460L + doe / 36_524L - doe / 146_096L) / 365L
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = (doy - (153L * mp + 2L) / 5L + 1L).toInt()
        val m = (mp + (if (mp < 10L) 3L else -9L)).toInt()
        val year = (y + (if (m <= 2) 1L else 0L)).toInt()
        return "${year.toString().padStart(4, '0')}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}T$hh:$mm:$ss"
    }

    override suspend fun markNotificationRead(notificationId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            database.integrationsQueries.markNotificationRead(notificationId)
            AppResult.Success(Unit)
        }

    override suspend fun markAllNotificationsRead(userId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            database.integrationsQueries.markAllNotificationsRead(userId)
            AppResult.Success(Unit)
        }

    override suspend fun deleteNotification(userId: String, notificationId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            notifier.cancelReminder(notificationId)
            if (userId != "local-user") {
                apiClient?.deleteReminder(notificationId)
            }
            database.integrationsQueries.deleteNotificationById(notificationId)
            AppResult.Success(Unit)
        }

    override suspend fun connectGoogleCalendar(
        userId: String,
        authCode: String,
        redirectUri: String?,
    ): AppResult<GoogleIntegrationState> = withContext(Dispatchers.Default) {
        connectGoogleCalendarInternal(userId, authCode, redirectUri)
    }

    private suspend fun connectGoogleCalendarInternal(
        userId: String,
        authCode: String,
        redirectUri: String?,
    ): AppResult<GoogleIntegrationState> {
        val current = observeGoogleIntegration(userId).first()
        val remote = if (userId != "local-user" && authCode != "oauth-local-demo") {
            apiClient?.connectGoogleIntegration(authCode, redirectUri)
        } else {
            null
        }
        if (remote is AppResult.Failure) {
            return remote
        }
        val now = clock.nowMillis()
        val scope = if (remote is AppResult.Success) {
            remote.value.scope ?: "https://www.googleapis.com/auth/calendar.events"
        } else {
            "https://www.googleapis.com/auth/calendar.events"
        }
        database.integrationsQueries.upsertGoogleIntegration(
            user_id = userId,
            connected = 1L,
            provider = "google_calendar",
            scope = scope,
            push_token = current.pushToken,
            updated_at = now,
        )
        database.integrationsQueries.upsertNotification(
            id = idGenerator.nextId(),
            user_id = userId,
            title = "Google Calendar conectado",
            body = "Tus eventos podrán sincronizarse con Google Calendar.",
            kind = NotificationKind.GoogleSync.name,
            related_id = null,
            is_read = 0L,
            scheduled_at = now,
            created_at = now,
        )
        return AppResult.Success(
            GoogleIntegrationState(
                connected = true,
                provider = "google_calendar",
                scope = scope,
                pushToken = current.pushToken,
                updatedAtMillis = now,
            ),
        )
    }

    override suspend fun disconnectGoogleCalendar(userId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            if (userId != "local-user") {
                apiClient?.disconnectGoogleIntegration()
            }
            val current = observeGoogleIntegration(userId).first()
            database.integrationsQueries.upsertGoogleIntegration(
                user_id = userId,
                connected = 0L,
                provider = "google_calendar",
                scope = null,
                push_token = current.pushToken,
                updated_at = clock.nowMillis(),
            )
            AppResult.Success(Unit)
        }

    override suspend fun registerPushToken(userId: String, token: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            val trimmed = token.trim()
            if (trimmed.isBlank()) {
                return@withContext AppResult.Failure(AppError.Validation(message = "Token push vacío"))
            }
            val current = observeGoogleIntegration(userId).first()
            database.integrationsQueries.upsertGoogleIntegration(
                user_id = userId,
                connected = if (current.connected) 1L else 0L,
                provider = current.provider,
                scope = current.scope,
                push_token = trimmed,
                updated_at = clock.nowMillis(),
            )
            AppResult.Success(Unit)
        }
}
