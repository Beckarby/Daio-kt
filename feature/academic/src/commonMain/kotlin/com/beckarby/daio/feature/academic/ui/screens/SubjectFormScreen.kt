package com.beckarby.daio.feature.academic.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioAutocomplete
import com.beckarby.daio.core.designsystem.components.DaioAutocompleteSuggestion
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioDayPicker
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioSegmentedControl
import com.beckarby.daio.core.designsystem.components.DaioSelect
import com.beckarby.daio.core.designsystem.components.DaioStepper
import com.beckarby.daio.core.designsystem.components.DaioSwitch
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.academic.domain.model.GradingScale
import com.beckarby.daio.feature.academic.domain.model.ScheduleBlockType
import com.beckarby.daio.feature.academic.domain.model.Teacher
import com.beckarby.daio.feature.academic.presentation.SubjectFormUiState

private val WeekDays = listOf("LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB")

/**
 * 10_Nueva_materia (reused for creating and editing a subject)
 */
@Composable
internal fun SubjectFormScreen(
    state: SubjectFormUiState,
    onBackClick: () -> Unit,
    onNameChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onCreditsChange: (Int) -> Unit,
    onClassroomChange: (String) -> Unit,
    onTeacherQueryChange: (String) -> Unit,
    onTeacherSelected: (Teacher) -> Unit,
    onCreateNewTeacher: () -> Unit,
    onTeacherEmailChange: (String) -> Unit,
    onToggleDay: (Int, String) -> Unit,
    onBlockStartTimeChange: (Int, String) -> Unit,
    onBlockEndTimeChange: (Int, String) -> Unit,
    onBlockTypeChange: (Int, ScheduleBlockType) -> Unit,
    onBlockClassroomChange: (Int, String) -> Unit,
    onAddScheduleBlock: () -> Unit,
    onRemoveScheduleBlock: (Int) -> Unit,
    onGradingScaleSelected: (GradingScale) -> Unit,
    onPassingGradeChange: (String) -> Unit,
    onLinkToCurriculumChange: (Boolean) -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filteredSuggestions = remember(state.availableTeachers, state.teacherQuery) {
        val q = state.teacherQuery.trim().lowercase()
        val matching = if (q.isEmpty()) {
            state.availableTeachers
        } else {
            state.availableTeachers.filter {
                it.name.lowercase().contains(q) || (it.email?.lowercase()?.contains(q) == true)
            }
        }
        matching.map { teacher ->
            DaioAutocompleteSuggestion(
                id = teacher.id,
                title = teacher.name,
                subtitle = teacher.email,
            )
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = if (state.isEditMode) "Editar Materia" else "Nueva Materia",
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
                // 1. General Information
                Text("1. Información General", style = MaterialTheme.typography.titleMedium)
                DaioCard(variant = DaioCardVariant.Filled) {
                    DaioTextField(
                        value = state.name,
                        onValueChange = onNameChange,
                        label = "Nombre de la Asignatura",
                        placeholder = "Ej. Sistemas Distribuidos",
                        errorText = state.nameError,
                        maxLength = 60,
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                        verticalAlignment = Alignment.Top,
                    ) {
                        DaioTextField(
                            value = state.code,
                            onValueChange = onCodeChange,
                            label = "Código",
                            placeholder = "INF-312",
                            errorText = state.codeError,
                            modifier = Modifier.weight(1f),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Créditos Académicos",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            DaioStepper(
                                value = state.credits,
                                onValueChange = onCreditsChange,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                // 2. Teacher & Classroom
                Text("2. Asignación Docente & Aula", style = MaterialTheme.typography.titleMedium)
                DaioCard(variant = DaioCardVariant.Filled) {
                    DaioAutocomplete(
                        query = state.teacherQuery,
                        onQueryChange = onTeacherQueryChange,
                        suggestions = filteredSuggestions,
                        selectedId = state.selectedTeacherId,
                        onSuggestionSelected = { suggestion ->
                            state.availableTeachers.firstOrNull { it.id == suggestion.id }?.let(onTeacherSelected)
                        },
                        label = "Nombre del Docente",
                        placeholder = "Ej. Dra. Elena Ríos",
                        suggestionsHeader = "DOCENTES REGISTRADOS",
                        emptyActionLabel = "Crear docente \"${state.teacherQuery.trim()}\"",
                        onEmptyActionClick = onCreateNewTeacher,
                        leadingIcon = { Icon(DaioIcons.Person, contentDescription = null) },
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = state.teacherEmail,
                        onValueChange = onTeacherEmailChange,
                        label = "Correo Institucional del Docente",
                        placeholder = "docente@universidad.edu",
                        leadingIcon = { Icon(DaioIcons.Mail, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = state.classroom,
                        onValueChange = onClassroomChange,
                        label = "Aula de Clase",
                        placeholder = "Lab B-105",
                    )
                }

                // 3. Schedule Blocks
                Text("3. Horario de Clases", style = MaterialTheme.typography.titleMedium)
                DaioCard(variant = DaioCardVariant.Filled) {
                    state.scheduleBlocks.forEachIndexed { index, block ->
                        if (index > 0) {
                            Spacer(Modifier.height(DaioSpacing.md))
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(DaioSpacing.md))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Bloque ${index + 1}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            if (state.scheduleBlocks.size > 1) {
                                TextButton(onClick = { onRemoveScheduleBlock(index) }) {
                                    Text(DaioTheme.strings.removeLabel, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        Spacer(Modifier.height(DaioSpacing.xs))
                        DaioDayPicker(
                            days = WeekDays,
                            selectedDays = block.selectedDays,
                            onToggleDay = { day -> onToggleDay(index, day) },
                        )
                        Spacer(Modifier.height(DaioSpacing.md))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                        ) {
                            DaioTextField(
                                value = block.startTime,
                                onValueChange = { onBlockStartTimeChange(index, it) },
                                label = "Hora Inicio",
                                placeholder = "08:00",
                                leadingIcon = { Icon(DaioIcons.Clock, contentDescription = null) },
                                modifier = Modifier.weight(1f),
                            )
                            DaioTextField(
                                value = block.endTime,
                                onValueChange = { onBlockEndTimeChange(index, it) },
                                label = "Hora Fin",
                                placeholder = "10:00",
                                leadingIcon = { Icon(DaioIcons.Clock, contentDescription = null) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(DaioSpacing.md))
                        DaioSegmentedControl(
                            options = ScheduleBlockType.entries.map { it.label },
                            selectedIndex = ScheduleBlockType.entries.indexOf(block.type),
                            onOptionSelected = { idx ->
                                onBlockTypeChange(index, ScheduleBlockType.entries[idx])
                            },
                        )
                        Spacer(Modifier.height(DaioSpacing.sm))
                        DaioTextField(
                            value = block.classroom,
                            onValueChange = { onBlockClassroomChange(index, it) },
                            label = "Aula del bloque (opcional)",
                            placeholder = state.classroom.ifBlank { "Ej. Laboratorio 102" },
                        )
                    }

                    if (state.scheduleError != null) {
                        Spacer(Modifier.height(DaioSpacing.sm))
                        Text(
                            text = state.scheduleError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioButton(
                        text = DaioTheme.strings.addScheduleBlockButton,
                        onClick = onAddScheduleBlock,
                        variant = DaioButtonVariant.Secondary,
                    )
                }

                // 4. Grading Configuration
                Text("4. Configuración de Calificación", style = MaterialTheme.typography.titleMedium)
                DaioCard(variant = DaioCardVariant.Filled) {
                    DaioSelect(
                        selectedLabel = state.gradingScale.displayName,
                        options = GradingScale.entries.map { it to it.displayName },
                        onOptionSelected = onGradingScaleSelected,
                        label = "Sistema de Calificación",
                    )
                    if (state.gradingScale != GradingScale.PassFail) {
                        Spacer(Modifier.height(DaioSpacing.md))
                        DaioTextField(
                            value = state.passingGradeText,
                            onValueChange = onPassingGradeChange,
                            label = "Nota Mínima Aprobatoria",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        )
                    }
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioSwitch(
                        checked = state.linkToCurriculum,
                        onCheckedChange = onLinkToCurriculumChange,
                        label = "Asociar al Pensum Actual",
                    )
                }

                DaioButton(
                    text = if (state.isSaving) "Guardando..." else "Guardar Materia",
                    onClick = onSaveClick,
                    enabled = !state.isSaving,
                    variant = DaioButtonVariant.Primary,
                )
                DaioButton(
                    text = DaioTheme.strings.cancelLabel,
                    onClick = onBackClick,
                    variant = DaioButtonVariant.Secondary,
                )
            }
        }
    }
}
