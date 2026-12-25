package com.beckarby.daio.feature.planning.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioCheckbox
import com.beckarby.daio.core.designsystem.components.DaioDialog
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioSwitch
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.components.DaioSubSectionLabel
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.planning.presentation.EventDetailUi

/**
 * 17_Detalle_de_evento
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EventDetailScreen(
    detail: EventDetailUi?,
    onBackClick: () -> Unit,
    onToggleTopic: (topicId: String, currentlyReviewed: Boolean) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onEditClick: () -> Unit,
    onDeleteConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = DaioTheme.strings
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = s.tr("Evento", "Event"),
                onBackClick = onBackClick,
                backContentDescription = s.backLabel,
                centered = false,
            )
        },
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background,
        ) {
            if (detail == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(s.tr("Evento no encontrado", "Event not found"), style = MaterialTheme.typography.bodyLarge)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(DaioSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(DaioSpacing.lg),
                ) {
                    // Header Card
                    DaioCard(variant = DaioCardVariant.Filled) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
                        ) {
                            DaioStatusBadge(DaioStatusLevel.Success, detail.eventTypeLabel)
                            DaioStatusBadge(DaioStatusLevel.Neutral, detail.modalityLabel)
                        }
                        Spacer(Modifier.height(DaioSpacing.md))
                        Text(
                            text = detail.title,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Spacer(Modifier.height(DaioSpacing.xs))
                        Text(
                            text = detail.subjectLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (detail.evaluationLabel != null) {
                            Spacer(Modifier.height(DaioSpacing.xs))
                            Text(
                                text = "${s.tr("Evaluación vinculada", "Linked evaluation")}: ${detail.evaluationLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Schedule & Location
                    DaioCard(variant = DaioCardVariant.Filled) {
                        DaioSubSectionLabel(s.tr("Programación y espacio", "Schedule & location"))
                        Spacer(Modifier.height(DaioSpacing.md))
                        EventInfoRow(
                            icon = { Icon(DaioIcons.Calendar, null, Modifier.size(18.dp)) },
                            label = s.tr("Fecha y Horario", "Date & Time"),
                            value = "${detail.dateLabel} · ${detail.timeRangeLabel}",
                        )
                        Spacer(Modifier.height(DaioSpacing.sm))
                        EventInfoRow(
                            icon = { Icon(DaioIcons.Clock, null, Modifier.size(18.dp)) },
                            label = s.tr("Ubicación y Modalidad", "Location & Modality"),
                            value = "${detail.locationLabel} (${detail.modalityLabel})",
                        )
                        if (!detail.teacherName.isNullOrBlank()) {
                            Spacer(Modifier.height(DaioSpacing.sm))
                            EventInfoRow(
                                icon = { Icon(DaioIcons.Person, null, Modifier.size(18.dp)) },
                                label = s.tr("Docente a Cargo", "Teacher"),
                                value = detail.teacherName,
                            )
                        }
                    }

                    // Academic Detail & Topics
                    DaioCard(variant = DaioCardVariant.Filled) {
                        DaioSubSectionLabel(s.tr("Detalle académico", "Academic details"))
                        Spacer(Modifier.height(DaioSpacing.sm))
                        Text(
                            text = detail.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (detail.topics.isNotEmpty()) {
                            Spacer(Modifier.height(DaioSpacing.md))
                            val reviewedCount = detail.topics.count { it.isReviewed }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = s.tr("Unidades Temáticas a Evaluar", "Topics to Review"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = s.tr("$reviewedCount de ${detail.topics.size} repasados", "$reviewedCount of ${detail.topics.size} reviewed"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Spacer(Modifier.height(DaioSpacing.sm))
                            Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.xs)) {
                                detail.topics.forEach { topic ->
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                    ) {
                                        DaioCheckbox(
                                            checked = topic.isReviewed,
                                            onCheckedChange = {
                                                onToggleTopic(topic.id, topic.isReviewed)
                                            },
                                            label = topic.title,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = DaioSpacing.sm),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Requirements
                    if (detail.requirements.isNotEmpty()) {
                        DaioCard(variant = DaioCardVariant.Filled) {
                            DaioSubSectionLabel(s.tr("Recursos y requisitos", "Materials & requirements"))
                            Spacer(Modifier.height(DaioSpacing.sm))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                            ) {
                                detail.requirements.forEach { req ->
                                    DaioStatusBadge(
                                        level = DaioStatusLevel.Info,
                                        label = req.title,
                                    )
                                }
                            }
                        }
                    }

                    // Reminders & Google Calendar
                    DaioCard(variant = DaioCardVariant.Filled) {
                        DaioSubSectionLabel(s.tr("Recordatorios y sincronización", "Reminders & sync"))
                        Spacer(Modifier.height(DaioSpacing.sm))
                        DaioSwitch(
                            checked = detail.reminderEnabled,
                            onCheckedChange = onToggleReminder,
                            label = "${s.tr("Alarma de recordatorio", "Reminder alarm")} (${detail.reminderLabel})",
                        )
                        Spacer(Modifier.height(DaioSpacing.xs))
                        DaioStatusBadge(
                            level = if (detail.syncGoogleCalendar) DaioStatusLevel.Success else DaioStatusLevel.Neutral,
                            label = if (detail.syncGoogleCalendar) {
                                s.tr("Sincronizar con Google Calendar activado", "Google Calendar sync enabled")
                            } else {
                                s.tr("Google Calendar no vinculado", "Google Calendar not linked")
                            },
                        )
                    }

                    DaioButton(
                        text = s.tr("Modificar Evento", "Edit Event"),
                        onClick = onEditClick,
                        variant = DaioButtonVariant.Secondary,
                    )
                    DaioButton(
                        text = s.tr("Eliminar Evento", "Delete Event"),
                        onClick = { showDeleteConfirm = true },
                        variant = DaioButtonVariant.Destructive,
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        DaioDialog(
            title = s.tr("Eliminar evento", "Delete event"),
            message = s.tr("¿Seguro que deseas eliminar este evento?", "Are you sure you want to delete this event?"),
            confirmLabel = s.deleteConfirmLabel,
            dismissLabel = s.cancelLabel,
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDeleteConfirm()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun EventInfoRow(
    icon: @Composable () -> Unit,
    label: String,
    value: String,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DaioSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Spacer(Modifier.width(DaioSpacing.md))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}
