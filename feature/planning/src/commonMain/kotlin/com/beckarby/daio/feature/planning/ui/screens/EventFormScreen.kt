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
import com.beckarby.daio.core.designsystem.components.DaioCheckbox
import com.beckarby.daio.core.designsystem.components.DaioDateField
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioSegmentedControl
import com.beckarby.daio.core.designsystem.components.DaioSelect
import com.beckarby.daio.core.designsystem.components.DaioSwitch
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTimeField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.planning.domain.model.AttendanceModality
import com.beckarby.daio.feature.planning.domain.model.EventType
import com.beckarby.daio.feature.planning.presentation.EventAlarmPrefs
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
    val s = DaioTheme.strings
    val subjectOptions = remember(state.availableSubjects, s.isEnglish) {
        listOf<Pair<String?, String>>(null to s.tr("Sin materia asociada", "No linked subject")) +
            state.availableSubjects.map { it.id to "${it.code} · ${it.name}" }
    }
    val evaluationOptions = remember(state.availableEvaluations, state.selectedSubjectId, s.isEnglish) {
        val filtered = if (state.selectedSubjectId == null) {
            state.availableEvaluations
        } else {
            state.availableEvaluations.filter { it.subjectId == state.selectedSubjectId }
        }
        listOf<Pair<String?, String>>(null to s.tr("Sin evaluación vinculada", "No linked evaluation")) +
            filtered.map { it.id to "${it.name} (${it.weightPercent.toInt()}%)" }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = if (state.isEditMode) s.tr("Editar Evento", "Edit Event") else s.tr("Nuevo Evento", "New Event"),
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
                // 1. Event Type
                Text(s.tr("1. Tipo de Evento", "1. Event Type"), style = MaterialTheme.typography.titleMedium)
                DaioSelect(
                    selectedLabel = state.eventType.label,
                    options = EventType.entries.map { it to it.label },
                    onOptionSelected = onEventTypeSelected,
                )

                // Main Data
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(s.tr("Datos Principales", "Main Details"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = state.title,
                        onValueChange = onTitleChange,
                        label = s.tr("Título del Evento", "Event Title"),
                        placeholder = s.tr("Ej. Parcial II - Estructuras de Datos", "e.g. Midterm II - Data Structures"),
                        errorText = state.titleError,
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioSelect(
                        selectedLabel = state.selectedSubjectLabel,
                        options = subjectOptions,
                        onOptionSelected = onSubjectSelected,
                        label = s.tr("Materia Asociada", "Linked Subject"),
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioSelect(
                        selectedLabel = state.selectedEvaluationLabel,
                        options = evaluationOptions,
                        onOptionSelected = onEvaluationSelected,
                        label = s.tr("Evaluación Asociada (opcional)", "Linked Evaluation (optional)"),
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = state.description,
                        onValueChange = onDescriptionChange,
                        label = s.tr("Descripción o Temario a Evaluar", "Description or Topics"),
                        placeholder = s.tr("Unidades, temas o notas...", "Units, topics or notes..."),
                        singleLine = false,
                    )
                }

                // Date & Time
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(s.tr("Fecha y Horario", "Date & Time"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioDateField(
                        value = state.eventDate,
                        onValueChange = onDateChange,
                        label = s.tr("Fecha Programada", "Scheduled Date"),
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
                                label = s.tr("Hora Inicio", "Start Time"),
                                modifier = Modifier.weight(1f),
                            )
                            DaioTimeField(
                                value = state.endTime,
                                onValueChange = onEndTimeChange,
                                label = s.tr("Hora Fin", "End Time"),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioSwitch(
                        checked = state.isAllDay,
                        onCheckedChange = onAllDayChange,
                        label = s.tr("Evento de todo el día", "All-day event"),
                    )
                    DaioSwitch(
                        checked = state.repeatWeekly,
                        onCheckedChange = onRepeatWeeklyChange,
                        label = s.tr("Repetir semanalmente", "Repeat weekly"),
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    Text(s.tr("Modalidad de Asistencia", "Attendance Modality"), style = MaterialTheme.typography.labelMedium)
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
                        label = s.tr("Ubicación del Evento", "Event Location"),
                        placeholder = s.tr("Ej. Aula Magna 3", "e.g. Hall 3"),
                    )
                }

                // Topics to review
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(s.tr("Unidades Temáticas a Evaluar", "Topics to Review"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(DaioSpacing.sm))
                    state.topics.forEachIndexed { idx, topic ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("• $topic", modifier = Modifier.weight(1f))
                            IconButton(onClick = { onRemoveTopic(idx) }) {
                                Icon(DaioIcons.Close, contentDescription = s.tr("Quitar tema", "Remove topic"))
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
                            placeholder = s.tr("Agregar tema (ej. Árboles AVL)", "Add topic (e.g. AVL Trees)"),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onAddTopic) {
                            Icon(DaioIcons.Add, contentDescription = s.tr("Agregar tema", "Add topic"))
                        }
                    }
                }

                // Materials & Requirements
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(s.tr("Materiales y Requisitos", "Materials & Requirements"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(DaioSpacing.sm))
                    state.requirements.forEachIndexed { idx, req ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("• $req", modifier = Modifier.weight(1f))
                            IconButton(onClick = { onRemoveRequirement(idx) }) {
                                Icon(DaioIcons.Close, contentDescription = s.tr("Quitar requisito", "Remove requirement"))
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
                            placeholder = s.tr("Agregar requisito (ej. Calculadora)", "Add requirement (e.g. Calculator)"),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onAddRequirement) {
                            Icon(DaioIcons.Add, contentDescription = s.tr("Agregar requisito", "Add requirement"))
                        }
                    }
                }

                // Sync & Alarms
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(s.tr("Sincronización y Alarmas", "Sync & Alarms"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioSwitch(
                        checked = state.syncGoogleCalendar,
                        onCheckedChange = onSyncGoogleCalendarChange,
                        label = s.tr("Sincronizar con Google Calendar", "Sync with Google Calendar"),
                    )
                    Spacer(Modifier.height(DaioSpacing.sm))
                    val activeAlarms = EventAlarmPrefs.decode(state.reminderMinutes)
                    Text(s.tr("Anticipación de Alarma (puedes elegir varias)", "Alarm Lead Times (multi-select)"), style = MaterialTheme.typography.labelMedium)
                    DaioCheckbox(
                        checked = 1440 in activeAlarms,
                        onCheckedChange = { onReminderMinutesSelected(EventAlarmPrefs.toggle(state.reminderMinutes, 1440)) },
                        label = s.tr("1 día antes", "1 day before"),
                    )
                    DaioCheckbox(
                        checked = 60 in activeAlarms,
                        onCheckedChange = { onReminderMinutesSelected(EventAlarmPrefs.toggle(state.reminderMinutes, 60)) },
                        label = s.tr("1 hora antes", "1 hour before"),
                    )
                    DaioCheckbox(
                        checked = 10 in activeAlarms,
                        onCheckedChange = { onReminderMinutesSelected(EventAlarmPrefs.toggle(state.reminderMinutes, 10)) },
                        label = s.tr("10 minutos antes", "10 minutes before"),
                    )
                }

                DaioButton(
                    text = if (state.isSaving) s.tr("Guardando...", "Saving...") else if (state.isEditMode) s.saveChangesButton else s.tr("Crear Evento", "Create Event"),
                    onClick = onSaveClick,
                    enabled = !state.isSaving,
                    variant = DaioButtonVariant.Primary,
                )
                DaioButton(
                    text = s.cancelLabel,
                    onClick = onBackClick,
                    variant = DaioButtonVariant.Secondary,
                )
            }
        }
    }
}
