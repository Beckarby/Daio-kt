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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.platform.NotificationPermissionStatus
import com.beckarby.daio.feature.planning.presentation.NotificationsUiState

@Composable
fun NotificationsScreen(
    state: NotificationsUiState,
    onBackClick: () -> Unit,
    onRequestPermission: () -> Unit,
    onScheduleTestReminder: () -> Unit,
    onRegisterPushToken: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = "Notificaciones",
                onBackClick = onBackClick,
                backContentDescription = "Volver",
                actions = {
                    if (state.unreadCount > 0) {
                        TextButton(onClick = onMarkAllRead) { Text("Leer todo") }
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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(DaioSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
            ) {
                item {
                    DaioCard(variant = DaioCardVariant.Filled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Permisos y Push",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            val permLevel = if (state.permissionStatus == NotificationPermissionStatus.Granted) {
                                DaioStatusLevel.Success
                            } else {
                                DaioStatusLevel.Warning
                            }
                            DaioStatusBadge(permLevel, state.permissionStatus.name)
                        }
                        Spacer(Modifier.height(DaioSpacing.xs))
                        val tokenText = state.googleIntegration.pushToken
                            ?: "Token push aún no registrado"
                        Text(
                            text = "Token FCM/APNs: $tokenText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(DaioSpacing.sm))
                        Row(horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                            if (state.permissionStatus != NotificationPermissionStatus.Granted) {
                                DaioButton(
                                    text = "Activar permisos",
                                    onClick = onRequestPermission,
                                    variant = DaioButtonVariant.Primary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            DaioButton(
                                text = "Registrar token",
                                onClick = onRegisterPushToken,
                                variant = DaioButtonVariant.Secondary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(DaioSpacing.xs))
                        DaioButton(
                            text = "Programar recordatorio local (sin conexión)",
                            onClick = onScheduleTestReminder,
                            variant = DaioButtonVariant.Primary,
                        )
                    }
                }

                if (state.notifications.isEmpty()) {
                    item {
                        DaioEmptyState(
                            title = "Sin notificaciones",
                            description = "Aquí aparecerán tus recordatorios locales y avisos de sincronización.",
                        )
                    }
                } else {
                    items(state.notifications, key = { it.id }) { item ->
                        DaioCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onMarkRead(item.id) },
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
                                if (!item.isRead) {
                                    DaioStatusBadge(DaioStatusLevel.Success, "Nuevo")
                                }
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
