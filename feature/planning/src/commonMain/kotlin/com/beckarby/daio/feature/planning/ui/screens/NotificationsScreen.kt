package com.beckarby.daio.feature.planning.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioSegmentedControl
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.planning.domain.model.NotificationItem
import com.beckarby.daio.feature.planning.domain.usecase.CalendarEngine
import com.beckarby.daio.feature.planning.presentation.NotificationsUiState
import com.beckarby.daio.feature.planning.presentation.ShareOfferUi

@Composable
fun NotificationsScreen(
    state: NotificationsUiState,
    onBackClick: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteNotification: ((String) -> Unit)? = null,
    onSendTestNotification: (() -> Unit)? = null,
    incomingShares: List<ShareOfferUi> = emptyList(),
    isLoadingShares: Boolean = false,
    sharesFeedback: String? = null,
    initialShowInvitationsTab: Boolean = false,
    onRefreshShares: (() -> Unit)? = null,
    onAcceptShare: ((String) -> Unit)? = null,
    onRejectShare: ((String) -> Unit)? = null,
    onDismissSharesFeedback: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = DaioTheme.strings
    var selectedNotification by remember { mutableStateOf<NotificationItem?>(null) }
    var showInvitationsTab by remember(initialShowInvitationsTab) {
        mutableStateOf(initialShowInvitationsTab && onRefreshShares != null)
    }

    androidx.compose.runtime.LaunchedEffect(initialShowInvitationsTab) {
        if (initialShowInvitationsTab && onRefreshShares != null) {
            onRefreshShares()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = strings.notificationsTitle,
                onBackClick = onBackClick,
                backContentDescription = strings.backLabel,
                actions = {
                    if (showInvitationsTab && onRefreshShares != null) {
                        IconButton(onClick = onRefreshShares, enabled = !isLoadingShares) {
                            Icon(DaioIcons.Refresh, contentDescription = strings.tr("Actualizar invitaciones", "Refresh invitations"))
                        }
                    } else if (!showInvitationsTab) {
                        if (onSendTestNotification != null) {
                            TextButton(onClick = onSendTestNotification) { Text(strings.tr("Probar", "Test")) }
                        }
                        if (state.unreadCount > 0) {
                            TextButton(onClick = onMarkAllRead) { Text(strings.readAllLabel) }
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (onRefreshShares != null) {
                    val reminderLabel = if (state.unreadCount > 0) {
                        "${strings.remindersTabLabel} (${state.unreadCount})"
                    } else {
                        strings.remindersTabLabel
                    }
                    val invitesLabel = if (incomingShares.isNotEmpty()) {
                        "${strings.invitationsTabLabel} (${incomingShares.size})"
                    } else {
                        strings.invitationsTabLabel
                    }
                    DaioSegmentedControl(
                        options = listOf(reminderLabel, invitesLabel),
                        selectedIndex = if (showInvitationsTab) 1 else 0,
                        onOptionSelected = { idx ->
                            val nextShowInvitations = idx == 1
                            if (nextShowInvitations && !showInvitationsTab) {
                                showInvitationsTab = true
                                onRefreshShares()
                            } else {
                                showInvitationsTab = nextShowInvitations
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DaioSpacing.lg, vertical = DaioSpacing.sm),
                    )
                }

                if (showInvitationsTab) {
                    when {
                        isLoadingShares && incomingShares.isEmpty() -> {
                            DaioEmptyState(
                                title = strings.tr("Cargando invitaciones...", "Loading invitations..."),
                                description = strings.tr(
                                    "Consultando invitaciones pendientes en el servidor.",
                                    "Checking pending invitations on the server.",
                                ),
                            )
                        }
                        incomingShares.isEmpty() -> {
                            DaioEmptyState(
                                title = strings.tr("No tienes invitaciones pendientes", "No pending invitations"),
                                description = strings.tr(
                                    "Cuando un compañero te comparta una materia, documento o tarea aparecerá aquí.",
                                    "When a classmate shares a subject, document or task with you, it will appear here.",
                                ),
                            )
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(DaioSpacing.lg),
                                verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                            ) {
                                items(incomingShares, key = { it.offerId }) { offer ->
                                    DaioCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        variant = DaioCardVariant.Filled,
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            DaioStatusBadge(
                                                level = DaioStatusLevel.Info,
                                                label = offer.typeLabel,
                                            )
                                            Text(
                                                text = offer.fromUsername,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.height(DaioSpacing.xs))
                                        Text(
                                            text = offer.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                        if (!offer.createdAt.isNullOrBlank()) {
                                            Text(
                                                text = offer.createdAt.take(10),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.height(DaioSpacing.sm))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                                        ) {
                                            DaioButton(
                                                text = strings.tr("Aceptar", "Accept"),
                                                onClick = { onAcceptShare?.invoke(offer.offerId) },
                                                variant = DaioButtonVariant.Primary,
                                                modifier = Modifier.weight(1f),
                                                enabled = !isLoadingShares,
                                            )
                                            Spacer(Modifier.width(DaioSpacing.xs))
                                            DaioButton(
                                                text = strings.tr("Rechazar", "Decline"),
                                                onClick = { onRejectShare?.invoke(offer.offerId) },
                                                variant = DaioButtonVariant.Secondary,
                                                modifier = Modifier.weight(1f),
                                                enabled = !isLoadingShares,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (state.notifications.isEmpty()) {
                    DaioEmptyState(
                        title = strings.noNotificationsTitle,
                        description = strings.noNotificationsDesc,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(DaioSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                    ) {
                        items(state.notifications, key = { it.id }) { item ->
                            val dateLabel = formatNotificationDate(item.createdAtMillis)
                            DaioCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!item.isRead) onMarkRead(item.id)
                                        selectedNotification = item
                                    },
                                variant = if (item.isRead) DaioCardVariant.Outlined else DaioCardVariant.Filled,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    DaioStatusBadge(
                                        level = if (item.isRead) DaioStatusLevel.Neutral else DaioStatusLevel.Info,
                                        label = item.kind.label,
                                    )
                                    Text(
                                        text = dateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(DaioSpacing.xs))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = item.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (sharesFeedback != null) {
        AlertDialog(
            onDismissRequest = onDismissSharesFeedback,
            title = { Text("Invitaciones") },
            text = { Text(sharesFeedback) },
            confirmButton = {
                TextButton(onClick = onDismissSharesFeedback) { Text("Cerrar") }
            },
        )
    }

    val detail = selectedNotification
    if (detail != null) {
        AlertDialog(
            onDismissRequest = { selectedNotification = null },
            title = { Text(detail.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.xs)) {
                    DaioStatusBadge(DaioStatusLevel.Info, detail.kind.label)
                    Text(
                        text = "Fecha: ${formatNotificationDate(detail.createdAtMillis)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(DaioSpacing.xs))
                    Text(detail.body, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedNotification = null }) {
                    Text(strings.closeLabel)
                }
            },
            dismissButton = onDeleteNotification?.let { deleteFn ->
                {
                    TextButton(
                        onClick = {
                            deleteFn(detail.id)
                            selectedNotification = null
                        },
                    ) {
                        Text(
                            text = strings.tr("Eliminar", "Delete"),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
        )
    }
}

private fun formatNotificationDate(epochMillis: Long): String {
    val epochDays = epochMillis.floorDiv(86_400_000L)
    val (year, month, day) = CalendarEngine.fromEpochDays(epochDays)
    val secondsOfDay = ((epochMillis % 86_400_000L) + 86_400_000L) % 86_400_000L / 1000L
    val hour24 = (secondsOfDay / 3600L).toInt()
    val minute = ((secondsOfDay % 3600L) / 60L).toInt()
    val amPm = if (hour24 >= 12) "PM" else "AM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val dateIso = CalendarEngine.formatIso(year, month, day)
    return "$dateIso · $hour12:${minute.toString().padStart(2, '0')} $amPm"
}
