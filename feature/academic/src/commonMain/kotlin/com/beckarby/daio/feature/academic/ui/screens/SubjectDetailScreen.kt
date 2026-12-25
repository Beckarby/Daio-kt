package com.beckarby.daio.feature.academic.ui.screens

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
import com.beckarby.daio.core.designsystem.components.DaioDateField
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.academic.presentation.EvaluationDialogState
import com.beckarby.daio.feature.academic.presentation.EvaluationItemUi
import com.beckarby.daio.feature.academic.presentation.SubjectDetailUi
import com.beckarby.daio.feature.academic.ui.components.EvaluationRow
import com.beckarby.daio.feature.academic.ui.components.ScheduleBlockCard

/**
 * 09_Detalle_de_materia
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SubjectDetailScreen(
    detail: SubjectDetailUi?,
    evaluationDialog: EvaluationDialogState?,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onOpenDocumentsClick: () -> Unit,
    onExportPdfClick: (() -> Unit)? = null,
    isExportingPdf: Boolean = false,
    onShareSubjectClick: ((String) -> Unit)? = null,
    onAddEvaluationClick: () -> Unit,
    onEditEvaluationClick: (EvaluationItemUi) -> Unit,
    onDeleteEvaluationClick: (String) -> Unit,
    onDialogUpdate: ((EvaluationDialogState) -> EvaluationDialogState) -> Unit,
    onDialogDismiss: () -> Unit,
    onDialogConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = DaioTheme.strings
    var showShareDialog by remember { mutableStateOf(false) }
    var shareUsername by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = s.tr("Detalle de Materia", "Subject Details"),
                onBackClick = onBackClick,
                backContentDescription = s.backLabel,
                actions = {
                    if (onShareSubjectClick != null && detail != null) {
                        IconButton(onClick = { showShareDialog = true }) {
                            Icon(DaioIcons.Share, contentDescription = s.tr("Compartir materia", "Share subject"))
                        }
                    }
                    IconButton(onClick = onEditClick) {
                        Icon(DaioIcons.Edit, contentDescription = s.editSubjectContentDesc)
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
                    Text(s.tr("Materia no encontrada", "Subject not found"), style = MaterialTheme.typography.bodyLarge)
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
                            DaioStatusBadge(DaioStatusLevel.Success, detail.code)
                            if (detail.periodLabel.isNotBlank()) {
                                DaioStatusBadge(DaioStatusLevel.Neutral, detail.periodLabel)
                            }
                            DaioStatusBadge(DaioStatusLevel.Neutral, s.tr("Cursando actualmente", "Currently enrolled"))
                        }
                        Spacer(Modifier.height(DaioSpacing.md))
                        Text(
                            text = detail.name,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            text = "${s.tr("Código académico", "Academic code")} ${detail.code}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(DaioSpacing.md))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(DaioSpacing.md),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(s.tr("Créditos:", "Credits:"), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = detail.creditsLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }
                        Spacer(Modifier.height(DaioSpacing.sm))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(DaioSpacing.md),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(s.tr("Aula:", "Room:"), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = detail.classroomLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }
                    }

                    // Teacher & Schedule Card
                    DaioCard(variant = DaioCardVariant.Filled) {
                        Text(s.teacherAndScheduleTitle, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(DaioSpacing.md))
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
                                Surface(
                                    modifier = Modifier.size(40.dp),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = DaioIcons.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(DaioSpacing.md))
                                Column {
                                    Text(
                                        text = detail.teacherName ?: s.tr("Sin docente asignado", "No teacher assigned"),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                    if (!detail.teacherEmail.isNullOrBlank()) {
                                        Text(
                                            text = detail.teacherEmail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        if (detail.scheduleBlocks.isNotEmpty()) {
                            Spacer(Modifier.height(DaioSpacing.md))
                            Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                                detail.scheduleBlocks.forEach { block ->
                                    ScheduleBlockCard(block = block)
                                }
                            }
                        }
                    }

                    // Grades & Weighting Card
                    DaioCard(variant = DaioCardVariant.Filled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(s.gradesAndWeightsTitle, style = MaterialTheme.typography.titleMedium)
                            DaioStatusBadge(
                                level = if (detail.isWeightComplete) DaioStatusLevel.Success else DaioStatusLevel.Warning,
                                label = "${detail.totalWeightPercent.toInt()}% / 100%",
                            )
                        }
                        Spacer(Modifier.height(DaioSpacing.md))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(DaioSpacing.md),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(s.accumulatedGradeLabel, style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        text = detail.scaleDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = detail.accumulatedGradeLabel,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                    if (detail.maxGradeLabel.isNotBlank()) {
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = detail.maxGradeLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        if (detail.evaluations.isNotEmpty()) {
                            Spacer(Modifier.height(DaioSpacing.md))
                            Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                                detail.evaluations.forEach { eval ->
                                    EvaluationRow(
                                        item = eval,
                                        onClick = { onEditEvaluationClick(eval) },
                                        onDeleteClick = { onDeleteEvaluationClick(eval.id) },
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(DaioSpacing.md))
                        DaioButton(
                            text = DaioTheme.strings.addEvaluationButton,
                            onClick = onAddEvaluationClick,
                            variant = DaioButtonVariant.Secondary,
                        )
                    }

                    DaioButton(
                        text = DaioTheme.strings.subjectDocumentsButton,
                        onClick = onOpenDocumentsClick,
                        variant = DaioButtonVariant.Primary,
                    )
                    if (onExportPdfClick != null) {
                        DaioButton(
                            text = if (isExportingPdf) s.tr("Generando PDF...", "Generating PDF...") else s.tr("Exportar resumen PDF", "Export PDF summary"),
                            onClick = onExportPdfClick,
                            variant = DaioButtonVariant.Secondary,
                            enabled = !isExportingPdf,
                        )
                    }
                }
            }
        }
    }

    if (evaluationDialog != null) {
        EvaluationEditorDialog(
            state = evaluationDialog,
            onUpdate = onDialogUpdate,
            onDismiss = onDialogDismiss,
            onConfirm = onDialogConfirm,
        )
    }

    if (showShareDialog && onShareSubjectClick != null) {
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            title = { Text(s.tr("Compartir materia", "Share subject")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                    Text(
                        text = s.tr(
                            "Envía una invitación de esta materia a otro estudiante de Daio.",
                            "Send an invitation for this subject to another Daio student.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DaioTextField(
                        value = shareUsername,
                        onValueChange = { shareUsername = it },
                        label = s.tr("Usuario (@username)", "Username (@username)"),
                        placeholder = s.tr("ej. angel.cueche", "e.g. alex.smith"),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = shareUsername.isNotBlank(),
                    onClick = {
                        val cleaned = shareUsername.trim().removePrefix("@")
                        if (cleaned.isNotBlank()) {
                            onShareSubjectClick(cleaned)
                            shareUsername = ""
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
private fun EvaluationEditorDialog(
    state: EvaluationDialogState,
    onUpdate: ((EvaluationDialogState) -> EvaluationDialogState) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val s = DaioTheme.strings
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (state.evaluationId == null) s.tr("Nueva evaluación", "New evaluation") else s.tr("Editar evaluación", "Edit evaluation"),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                DaioTextField(
                    value = state.name,
                    onValueChange = { next -> onUpdate { it.copy(name = next) } },
                    label = s.tr("Nombre", "Name"),
                    placeholder = s.tr("Ej. Parcial I", "e.g. Midterm I"),
                )
                DaioTextField(
                    value = state.weightText,
                    onValueChange = { next -> onUpdate { it.copy(weightText = next) } },
                    label = s.tr("Ponderación (%)", "Weight (%)"),
                    placeholder = s.tr("Ej. 30", "e.g. 30"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                DaioTextField(
                    value = state.gradeText,
                    onValueChange = { next -> onUpdate { it.copy(gradeText = next) } },
                    label = s.tr("Nota (opcional)", "Grade (optional)"),
                    placeholder = s.tr("Ej. 18.0", "e.g. 18.0"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                DaioDateField(
                    value = state.dateLabel,
                    onValueChange = { next -> onUpdate { it.copy(dateLabel = next) } },
                    label = s.tr("Fecha de evaluación *", "Evaluation date *"),
                )
                if (state.error != null) {
                    Text(
                        text = state.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(DaioTheme.strings.saveButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(DaioTheme.strings.cancelLabel)
            }
        },
    )
}
