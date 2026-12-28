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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioDialog
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioPriorityIndicator
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.components.DaioSubSectionLabel
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.planning.domain.model.TaskStatus
import com.beckarby.daio.feature.planning.domain.repository.TaskLogEntry
import com.beckarby.daio.feature.planning.presentation.GradeDialogState
import com.beckarby.daio.feature.planning.presentation.TaskDetailUi

/**
 * 14_Detalle_de_tarea
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskDetailScreen(
    detail: TaskDetailUi?,
    gradeDialog: GradeDialogState?,
    onBackClick: () -> Unit,
    onMarkDeliveredClick: () -> Unit,
    onOpenGradeDialogClick: () -> Unit,
    onReopenPendingClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onGradeTextChange: (String) -> Unit,
    onGradeDismiss: () -> Unit,
    onGradeConfirm: () -> Unit,
    taskLogs: List<TaskLogEntry> = emptyList(),
    onAddTaskLogClick: (() -> Unit)? = null,
    onDeleteTaskLogClick: ((String) -> Unit)? = null,
    onShareTaskClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val s = DaioTheme.strings
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var shareEmail by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = s.tr("Detalle de Tarea", "Task Details"),
                onBackClick = onBackClick,
                backContentDescription = s.backLabel,
                centered = false,
                actions = {
                    if (detail != null && onShareTaskClick != null) {
                        IconButton(onClick = { showShareDialog = true }) {
                            Icon(DaioIcons.Share, contentDescription = s.tr("Compartir tarea", "Share task"))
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
            if (detail == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(s.tr("Tarea no encontrada", "Task not found"), style = MaterialTheme.typography.bodyLarge)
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
                            DaioStatusBadge(DaioStatusLevel.Neutral, detail.subjectBadgeLabel)
                            DaioPriorityIndicator(detail.priority, detail.priorityLabel)
                        }
                        Spacer(Modifier.height(DaioSpacing.md))
                        Text(
                            text = detail.title,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Spacer(Modifier.height(DaioSpacing.sm))
                        Text(
                            text = "${s.tr("Estado", "Status")}: ${detail.statusLabel}" +
                                (detail.gradeLabel?.let { " · ${s.tr("Nota", "Grade")}: $it" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${s.tr("Valor", "Weight")}: ${detail.weightLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Dates & Modality
                    DaioCard(variant = DaioCardVariant.Filled) {
                        DaioSubSectionLabel(s.tr("Fechas y modalidad", "Dates & modality"))
                        Spacer(Modifier.height(DaioSpacing.md))
                        DetailInfoTile(
                            icon = { Icon(DaioIcons.Calendar, null, Modifier.size(18.dp)) },
                            label = s.tr("Fecha de Vencimiento", "Due Date"),
                            value = detail.dueDateTimeLabel,
                        )
                        Spacer(Modifier.height(DaioSpacing.sm))
                        DetailInfoTile(
                            icon = { Icon(DaioIcons.Person, null, Modifier.size(18.dp)) },
                            label = s.tr("Modalidad de Entrega", "Submission Modality"),
                            value = detail.modalityLabel,
                        )
                    }

                    // Description & Rubric
                    DaioCard(variant = DaioCardVariant.Filled) {
                        DaioSubSectionLabel(s.tr("Descripción y rúbrica", "Description & rubric"))
                        Spacer(Modifier.height(DaioSpacing.sm))
                        Text(
                            text = detail.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (detail.criteria.isNotEmpty()) {
                            Spacer(Modifier.height(DaioSpacing.md))
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(DaioSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
                                ) {
                                    Text(
                                        text = s.tr("Criterios de evaluación", "Evaluation criteria"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    detail.criteria.forEach { criterion ->
                                        Text(
                                            text = "• ${criterion.description} (${criterion.weightPercent.toInt()}%)",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Attachments
                    if (detail.attachments.isNotEmpty()) {
                        DaioCard(variant = DaioCardVariant.Filled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                DaioSubSectionLabel(s.tr("Archivos y guías adjuntas", "Attached files & guides"))
                                Text(
                                    text = "${detail.attachments.size} ${s.tr("archivos", "files")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(DaioSpacing.md))
                            Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                                detail.attachments.forEach { file ->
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
                                            Icon(DaioIcons.Folder, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(DaioSpacing.sm))
                                            Column {
                                                Text(file.fileName, style = MaterialTheme.typography.bodyMedium)
                                                if (file.metaLabel.isNotBlank()) {
                                                    Text(
                                                        text = file.metaLabel,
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
                    }

                    // Task Logs (Historial de cumplimiento)
                    val canLogProgress = onAddTaskLogClick != null &&
                        (detail.status == TaskStatus.Pending || detail.status == TaskStatus.InProgress)
                    if (canLogProgress || taskLogs.isNotEmpty()) {
                        DaioCard(variant = DaioCardVariant.Filled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(s.tr("Historial de cumplimiento", "Progress history"), style = MaterialTheme.typography.titleMedium)
                                DaioStatusBadge(
                                    level = if (taskLogs.isEmpty()) DaioStatusLevel.Neutral else DaioStatusLevel.Success,
                                    label = "${taskLogs.size}",
                                )
                            }
                            Spacer(Modifier.height(DaioSpacing.sm))
                            if (taskLogs.isEmpty()) {
                                Text(
                                    text = s.tr("Aún no registras avances en esta tarea.", "No progress logs recorded yet."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.xs)) {
                                    taskLogs.forEach { log ->
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = DaioSpacing.md, vertical = DaioSpacing.xs),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = log.logDate.replace('T', ' ').take(16),
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    )
                                                    if (log.doneAt != null) {
                                                        Text(
                                                            text = s.tr("Registrado", "Logged"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                }
                                                if (onDeleteTaskLogClick != null) {
                                                    IconButton(onClick = { onDeleteTaskLogClick(log.id) }) {
                                                        Icon(
                                                            imageVector = DaioIcons.Delete,
                                                            contentDescription = s.tr("Eliminar registro", "Delete log"),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (canLogProgress) {
                                Spacer(Modifier.height(DaioSpacing.sm))
                                DaioButton(
                                    text = s.tr("Registrar avance", "Log progress"),
                                    onClick = onAddTaskLogClick,
                                    variant = DaioButtonVariant.Secondary,
                                )
                            }
                        }
                    }

                    // Actions
                    when (detail.status) {
                        TaskStatus.Draft, TaskStatus.Pending, TaskStatus.InProgress -> {
                            DaioButton(
                                text = DaioTheme.strings.markTaskDoneButton,
                                onClick = onMarkDeliveredClick,
                                variant = DaioButtonVariant.Primary,
                            )
                        }
                        TaskStatus.Delivered -> {
                            DaioButton(
                                text = DaioTheme.strings.registerGradeButton,
                                onClick = onOpenGradeDialogClick,
                                variant = DaioButtonVariant.Primary,
                            )
                            DaioButton(
                                text = DaioTheme.strings.backToPendingButton,
                                onClick = onReopenPendingClick,
                                variant = DaioButtonVariant.Secondary,
                            )
                        }
                        TaskStatus.Graded -> {
                            DaioButton(
                                text = DaioTheme.strings.reopenPendingButton,
                                onClick = onReopenPendingClick,
                                variant = DaioButtonVariant.Secondary,
                            )
                        }
                    }

                    DaioButton(
                        text = DaioTheme.strings.editTaskButton,
                        onClick = onEditClick,
                        variant = DaioButtonVariant.Secondary,
                    )

                    DaioButton(
                        text = DaioTheme.strings.deleteTaskButton,
                        onClick = { showDeleteConfirm = true },
                        variant = DaioButtonVariant.Destructive,
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        DaioDialog(
            title = s.deleteTaskTitle,
            message = s.tr("¿Seguro que deseas eliminar esta tarea?", "Are you sure you want to delete this task?"),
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

    if (gradeDialog != null) {
        AlertDialog(
            onDismissRequest = onGradeDismiss,
            title = { Text(s.registerGradeButton) },
            text = {
                Column {
                    DaioTextField(
                        value = gradeDialog.gradeText,
                        onValueChange = onGradeTextChange,
                        label = s.tr("Calificación obtenida", "Grade earned"),
                        placeholder = s.tr("Ej. 18.5", "e.g. 18.5"),
                        errorText = gradeDialog.error,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onGradeConfirm) { Text(s.saveButton) }
            },
            dismissButton = {
                TextButton(onClick = onGradeDismiss) { Text(s.cancelLabel) }
            },
        )
    }

    if (showShareDialog && onShareTaskClick != null) {
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            title = { Text(s.tr("Compartir tarea", "Share task")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                    Text(
                        text = s.tr(
                            "Envía una invitación de esta tarea a otro estudiante de Daio.",
                            "Send an invitation for this task to another Daio student.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DaioTextField(
                        value = shareEmail,
                        onValueChange = { shareEmail = it },
                        label = s.tr("Correo electrónico", "Email"),
                        placeholder = s.tr("ej. correo@ejemplo.com", "e.g. student@example.com"),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = shareEmail.isNotBlank(),
                    onClick = {
                        val cleaned = shareEmail.trim()
                        if (cleaned.isNotBlank()) {
                            onShareTaskClick(cleaned)
                            shareEmail = ""
                            showShareDialog = false
                        }
                    },
                ) {
                    Text(s.tr("Enviar", "Send"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showShareDialog = false }) { Text(s.cancelLabel) }
            },
        )
    }
}

@Composable
private fun DetailInfoTile(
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
