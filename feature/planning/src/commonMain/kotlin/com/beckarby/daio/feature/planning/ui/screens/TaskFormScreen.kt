package com.beckarby.daio.feature.planning.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioDateField
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioPriorityIndicator
import com.beckarby.daio.core.designsystem.components.DaioSelect
import com.beckarby.daio.core.designsystem.components.DaioStepper
import com.beckarby.daio.core.designsystem.components.DaioSwitch
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTimeField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.components.PriorityLevel
import com.beckarby.daio.core.designsystem.components.DaioSubSectionLabel
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.planning.domain.model.TaskModality
import com.beckarby.daio.feature.planning.domain.model.TaskPriority
import com.beckarby.daio.feature.planning.presentation.TaskFormUiState

/**
 * 13_Nueva_tarea (reused for creating and editing a task)
 */
@Composable
internal fun TaskFormScreen(
    state: TaskFormUiState,
    onBackClick: () -> Unit,
    onTitleChange: (String) -> Unit,
    onSubjectSelected: (String?) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onModalitySelected: (TaskModality) -> Unit,
    onTeamSizeChange: (Int) -> Unit,
    onDueDateChange: (String) -> Unit,
    onDueTimeChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onPrioritySelected: (TaskPriority) -> Unit,
    onAddCriterion: () -> Unit,
    onUpdateCriterion: (Int, String?, String?) -> Unit,
    onRemoveCriterion: (Int) -> Unit,
    onAddAttachment: () -> Unit,
    onRemoveAttachment: (Int) -> Unit,
    onRemind1dChange: (Boolean) -> Unit,
    onRemind2hChange: (Boolean) -> Unit,
    onSaveClick: (asDraft: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = DaioTheme.strings
    val subjectOptions = remember(state.availableSubjects, s.isEnglish) {
        listOf<Pair<String?, String>>(null to s.tr("Sin materia asignada", "No linked subject")) +
            state.availableSubjects.map { it.id to "${it.code} · ${it.name}" }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = if (state.isEditMode) s.editTaskButton else s.tr("Nueva Tarea", "New Task"),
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(DaioSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.lg),
            ) {
                // 1. Basic Info
                DaioCard(variant = DaioCardVariant.Filled) {
                    DaioSubSectionLabel(s.tr("Información básica", "Basic information"))
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = state.title,
                        onValueChange = onTitleChange,
                        label = s.tr("Título de la tarea *", "Task title *"),
                        placeholder = s.tr("Ej. Entrega Taller 2 - Algoritmos", "e.g. Workshop 2 - Algorithms"),
                        errorText = state.titleError,
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioSelect(
                        selectedLabel = state.selectedSubjectLabel,
                        options = subjectOptions,
                        onOptionSelected = onSubjectSelected,
                        label = s.tr("Materia asociada", "Linked subject"),
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = state.description,
                        onValueChange = onDescriptionChange,
                        label = s.tr("Descripción o instrucciones", "Description or instructions"),
                        placeholder = s.tr("Detalla los requisitos, formato de entrega o notas...", "Describe requirements, format or notes..."),
                        singleLine = false,
                    )
                }

                // 2. Modality
                DaioCard(variant = DaioCardVariant.Filled) {
                    DaioSubSectionLabel(s.tr("Modalidad / tipo de entrega", "Submission modality"))
                    Spacer(Modifier.height(DaioSpacing.md))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                    ) {
                        TaskModality.entries.forEach { modality ->
                            val selected = state.modality == modality
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 84.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onModalitySelected(modality) },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(DaioSpacing.sm),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = DaioIcons.Person,
                                        contentDescription = null,
                                        tint = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = modality.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = modality.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }

                    if (state.modality == TaskModality.Team) {
                        Spacer(Modifier.height(DaioSpacing.md))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(s.tr("Cantidad de integrantes", "Team size"), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = s.tr("Mínimo 3 personas", "Minimum 3 people"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            DaioStepper(
                                value = state.teamSize,
                                onValueChange = onTeamSizeChange,
                                minValue = 3,
                                maxValue = 20,
                            )
                        }
                    }
                }

                // 3. Dates & Evaluation
                DaioCard(variant = DaioCardVariant.Filled) {
                    DaioSubSectionLabel(s.tr("Fechas y evaluación", "Dates & grading"))
                    Spacer(Modifier.height(DaioSpacing.md))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                    ) {
                        DaioDateField(
                            value = state.dueDate,
                            onValueChange = onDueDateChange,
                            label = s.tr("Fecha límite", "Due date"),
                            modifier = Modifier.weight(1f),
                        )
                        DaioTimeField(
                            value = state.dueTime,
                            onValueChange = onDueTimeChange,
                            label = s.tr("Hora límite", "Due time"),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = state.weightText,
                        onValueChange = onWeightChange,
                        label = s.tr("Ponderación (%)", "Weight (%)"),
                        placeholder = "20",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    Text(
                        text = s.tr("Prioridad", "Priority"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(DaioSpacing.xs))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
                    ) {
                        listOf(
                            TaskPriority.Low to PriorityLevel.Low,
                            TaskPriority.Medium to PriorityLevel.Medium,
                            TaskPriority.High to PriorityLevel.High,
                        ).forEach { (prio, level) ->
                            val selected = state.priority == prio
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = DaioSpacing.minTouchTarget)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onPrioritySelected(prio) },
                                shape = MaterialTheme.shapes.medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = if (selected) {
                                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    null
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = DaioSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    DaioPriorityIndicator(
                                        level = level,
                                        label = prio.label,
                                        showContainer = false,
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Rubric Criteria
                DaioCard(variant = DaioCardVariant.Filled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DaioSubSectionLabel(s.tr("Rúbrica (criterios)", "Rubric criteria"))
                        TextButton(onClick = onAddCriterion) {
                            Text(s.addShortButton)
                        }
                    }
                    if (state.criteriaError != null) {
                        Text(
                            text = state.criteriaError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    state.criteria.forEachIndexed { index, criterion ->
                        Spacer(Modifier.height(DaioSpacing.sm))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DaioTextField(
                                value = criterion.description,
                                onValueChange = { onUpdateCriterion(index, it, null) },
                                label = s.tr("Criterio", "Criterion"),
                                modifier = Modifier.weight(2f),
                            )
                            DaioTextField(
                                value = criterion.weightText,
                                onValueChange = { onUpdateCriterion(index, null, it.filter(Char::isDigit)) },
                                label = "%",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onRemoveCriterion(index) }) {
                                Icon(DaioIcons.Close, contentDescription = s.tr("Quitar criterio", "Remove criterion"))
                            }
                        }
                    }
                }

                // 5. Attachments
                DaioCard(variant = DaioCardVariant.Filled) {
                    DaioSubSectionLabel(s.tr("Recursos y adjuntos", "Resources & attachments"))
                    Spacer(Modifier.height(DaioSpacing.sm))
                    state.attachments.forEachIndexed { index, attachment ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(DaioSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(DaioIcons.Folder, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(DaioSpacing.sm))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(attachment.fileName, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = attachment.metaLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onRemoveAttachment(index) }) {
                                    Icon(DaioIcons.Close, contentDescription = s.tr("Quitar adjunto", "Remove attachment"))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioButton(
                        text = s.tr("Adjuntar archivo o recurso", "Attach file or resource"),
                        onClick = onAddAttachment,
                        variant = DaioButtonVariant.Secondary,
                    )
                }

                // 6. Reminders
                DaioCard(variant = DaioCardVariant.Filled) {
                    DaioSubSectionLabel(s.tr("Recordatorios y notificaciones", "Reminders & notifications"))
                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioSwitch(
                        checked = state.remind1dBefore,
                        onCheckedChange = onRemind1dChange,
                        label = s.tr("Recordatorio 1 día antes", "Reminder 1 day before"),
                    )
                    DaioSwitch(
                        checked = state.remind2hBefore,
                        onCheckedChange = onRemind2hChange,
                        label = s.tr("Recordatorio 2 horas antes", "Reminder 2 hours before"),
                    )
                }

                DaioButton(
                    text = if (state.isSaving) s.tr("Guardando...", "Saving...") else s.tr("Crear y guardar tarea", "Save task"),
                    onClick = { onSaveClick(false) },
                    enabled = !state.isSaving,
                    variant = DaioButtonVariant.Primary,
                )
                DaioButton(
                    text = s.tr("Guardar como borrador", "Save as draft"),
                    onClick = { onSaveClick(true) },
                    enabled = !state.isSaving,
                    variant = DaioButtonVariant.Secondary,
                )
            }
        }
    }
}
