package com.beckarby.daio.feature.planning.domain.model

enum class SearchHitKind(val storageKey: String, val label: String) {
    Task("task", "Tarea"),
    Event("event", "Evento"),
    Subject("subject", "Materia"),
    Document("document", "Documento");

    companion object {
        fun fromStorage(value: String): SearchHitKind =
            entries.firstOrNull { it.storageKey.equals(value, ignoreCase = true) } ?: Task
    }
}

data class SearchHit(
    val kind: SearchHitKind,
    val id: String,
    val title: String,
)

data class PlanningLabel(
    val id: String,
    val name: String,
    val colorHex: String,
)

enum class NotificationKind(val label: String) {
    Reminder("Recordatorio"),
    GoogleSync("Google Calendar"),
    System("Sistema");

    companion object {
        fun fromStorage(value: String): NotificationKind =
            entries.firstOrNull { it.name == value } ?: Reminder
    }
}

data class NotificationItem(
    val id: String,
    val title: String,
    val body: String,
    val kind: NotificationKind,
    val relatedId: String?,
    val isRead: Boolean,
    val scheduledAtMillis: Long,
    val createdAtMillis: Long,
)

data class GoogleIntegrationState(
    val connected: Boolean = false,
    val provider: String = "google_calendar",
    val scope: String? = null,
    val pushToken: String? = null,
    val updatedAtMillis: Long = 0L,
)
