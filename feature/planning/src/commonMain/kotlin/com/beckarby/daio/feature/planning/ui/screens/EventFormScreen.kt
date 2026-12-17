package com.beckarby.daio.feature.planning.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioDateField
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioRadio
import com.beckarby.daio.core.designsystem.components.DaioSegmentedControl
import com.beckarby.daio.core.designsystem.components.DaioSelect
import com.beckarby.daio.core.designsystem.components.DaioSwitch
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTimeField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.feature.planning.domain.model.AttendanceModality
import com.beckarby.daio.feature.planning.domain.model.EventType
import com.beckarby.daio.feature.planning.presentation.EventFormUiState

/**
 * 16_Nuevo_evento (reused for creating and editing an event)
 */
@Composable
internal fun EventFormScreen(
    state: EventFormUiState,
    onBackClick: () -> Unit,
    onEventTypeSelected: (EventType) -> Unit,
    onTitleChange: (String) -> Unit,
    onSubjectSelected: (String?) -> Unit,
    onEvaluationSelected: (String?) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onDateChange: (String) -> Unit,
    onStartTimeChange: (String) -> Unit,
    onEndTimeChange: (String) -> Unit,
    onAllDayChange: (Boolean) -> Unit,
    onRepeatWeeklyChange: (Boolean) -> Unit,
    onModalitySelected: (AttendanceModality) -> Unit,
    onLocationChange: (String) -> Unit,
    onSyncGoogleCalendarChange: (Boolean) -> Unit,
    onReminderMinutesSelected: (Int) -> Unit,
    onNewTopicDraftChange: (String) -> Unit,
    onAddTopic: () -> Unit,
    onRemoveTopic: (Int) -> Unit,
    onNewRequirementDraftChange: (String) -> Unit,
    onAddRequirement: () -> Unit,
    onRemoveRequirement: (Int) -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val subjectOptions = remember(state.availableSubjects) {
        listOf<Pair<String?, String>>(null to "Sin materia asociada") +
            state.availableSubjects.map { it.id to "${it.code} · ${it.name}" }
    }
    val evaluationOptions = remember(state.availableEvaluations, state.selectedSubjectId) {
        val filtered = if (state.selectedSubjectId == null) {
            state.availableEvaluations
        } else {
            state.availableEvaluations.filter { it.subjectId == state.selectedSubjectId }
        }
        listOf<Pair<String?, String>>(null to "Sin evaluación vinculada") +
            filtered.map { it.id to "${it.name} (${it.weightPercent.toInt()}%)" }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = if (state.isEditMode) "Editar Evento" else "Nuevo Evento",
                onBackClick = onBackClick,
                backContentDescription = "Volver",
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
                // 1. Event Type
                Text("1. Tipo de Evento", style = MaterialTheme.typography.titleMedium)
                DaioSelect(
                    selectedLabel = state.eventType.label,
                    options = EventType.entries.map { it to it.label },
                    onOptionSelected = onEventTypeSelected,
                )

                // Main Data
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text("Datos Principales", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = state.title,
                        onValueChange = onTitleChange,
                        label = "Título del Evento",
                        placeholder = "Ej. Parcial II - Estructuras de Datos",
                        errorText = state.titleError,
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioSelect(
                        selectedLabel = state.selectedSubjectLabel,
                        options = subjectOptions,
                        onOptionSelected = onSubjectSelected,
                        label = "Materia Asociada",
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioSelect(
                        selectedLabel = state.selectedEvaluationLabel,
                        options = evaluationOptions,
                        onOptionSelected = onEvaluationSelected,
                        label = "Evaluación Asociada (opcional)",
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = state.description,
                        onValueChange = onDescriptionChange,
                        label = "Descripción o Temario a Evaluar",
                        placeholder = "Unidades, temas o notas...",
                        singleLine = false,
                    )
                }

                // Date & Time
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text("Fecha y Horario", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioDateField(
                        value = state.eventDate,
                        onValueChange = onDateChange,
                        label = "Fecha Programada",
                    )
                    if (!state.isAllDay) {
                        Spacer(Modifier.height(DaioSpacing.md))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                        ) {
                            DaioTimeField(
                                value = state.startTime,
                                onValueChange = onStartTimeChange,
                                label = "Hora Inicio",
                                modifier = Modifier.weight(1f),
                            )
                            DaioTimeField(
                                value = state.endTime,
                                onValueChange = onEndTimeChange,
                                label = "Hora Fin",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioSwitch(
                        checked = state.isAllDay,
                        onCheckedChange = onAllDayChange,
                        label = "Evento de todo el día",
                    )
                    DaioSwitch(
                        checked = state.repeatWeekly,
                        onCheckedChange = onRepeatWeeklyChange,
                        label = "Repetir semanalmente",
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    Text("Modalidad de Asistencia", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(DaioSpacing.xs))
                    DaioSegmentedControl(
                        options = AttendanceModality.entries.map { it.label },
                        selectedIndex = AttendanceModality.entries.indexOf(state.attendanceModality),
                        onOptionSelected = { idx -> onModalitySelected(AttendanceModality.entries[idx]) },
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = state.location,
                        onValueChange = onLocationChange,
                        label = "Ubicación del Evento",
                        placeholder = "Ej. Aula Magna 3",
                    )
                }

                // Topics to review
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text("Unidades Temáticas a Evaluar", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(DaioSpacing.sm))
                    state.topics.forEachIndexed { idx, topic ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("• $topic", modifier = Modifier.weight(1f))
                            IconButton(onClick = { onRemoveTopic(idx) }) {
                                Icon(DaioIcons.Close, contentDescription = "Quitar tema")
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                    ) {
                        DaioTextField(
                            value = state.newTopicDraft,
                            onValueChange = onNewTopicDraftChange,
                            placeholder = "Agregar tema (ej. Árboles AVL)",
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onAddTopic) {
                            Icon(DaioIcons.Add, contentDescription = "Agregar tema")
                        }
                    }
                }

                // Materials & Requirements
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text("Materiales y Requisitos", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(DaioSpacing.sm))
                    state.requirements.forEachIndexed { idx, req ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("• $req", modifier = Modifier.weight(1f))
                            IconButton(onClick = { onRemoveRequirement(idx) }) {
                                Icon(DaioIcons.Close, contentDescription = "Quitar requisito")
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                    ) {
                        DaioTextField(
                            value = state.newRequirementDraft,
                            onValueChange = onNewRequirementDraftChange,
                            placeholder = "Agregar requisito (ej. Calculadora)",
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onAddRequirement) {
                            Icon(DaioIcons.Add, contentDescription = "Agregar requisito")
                        }
                    }
                }

                // Sync & Alarms
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text("Sincronización y Alarmas", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioSwitch(
                        checked = state.syncGoogleCalendar,
                        onCheckedChange = onSyncGoogleCalendarChange,
                        label = "Sincronizar con Google Calendar",
                    )
                    Spacer(Modifier.height(DaioSpacing.sm))
                    Text("Anticipación de Alarma", style = MaterialTheme.typography.labelMedium)
                    DaioRadio(
                        selected = state.reminderMinutes == 10,
                        onClick = { onReminderMinutesSelected(10) },
                        label = "10 minutos antes",
                    )
                    DaioRadio(
                        selected = state.reminderMinutes == 60,
                        onClick = { onReminderMinutesSelected(60) },
                        label = "1 hora antes",
                    )
                    DaioRadio(
                        selected = state.reminderMinutes == 1440,
                        onClick = { onReminderMinutesSelected(1440) },
                        label = "1 día antes",
                    )
                }

                DaioButton(
                    text = if (state.isSaving) "Guardando..." else if (state.isEditMode) "Guardar Cambios" else "Crear Evento",
                    onClick = onSaveClick,
                    enabled = !state.isSaving,
                    variant = DaioButtonVariant.Primary,
                )
                DaioButton(
                    text = "Cancelar",
                    onClick = onBackClick,
                    variant = DaioButtonVariant.Secondary,
                )
            }
        }
    }
}
