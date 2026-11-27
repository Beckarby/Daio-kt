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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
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
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.planning.domain.model.NotificationItem
import com.beckarby.daio.feature.planning.domain.usecase.CalendarEngine
import com.beckarby.daio.feature.planning.presentation.NotificationsUiState

@Composable
fun NotificationsScreen(
    state: NotificationsUiState,
    onBackClick: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = DaioTheme.strings
    var selectedNotification by remember { mutableStateOf<NotificationItem?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = strings.notificationsTitle,
                onBackClick = onBackClick,
                backContentDescription = strings.backLabel,
                actions = {
                    if (state.unreadCount > 0) {
                        TextButton(onClick = onMarkAllRead) { Text(strings.readAllLabel) }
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
            if (state.notifications.isEmpty()) {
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
                    Text("Cerrar")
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
