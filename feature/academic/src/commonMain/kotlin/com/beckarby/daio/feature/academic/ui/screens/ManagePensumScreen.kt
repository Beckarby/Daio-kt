package com.beckarby.daio.feature.academic.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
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
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioSelect
import com.beckarby.daio.core.designsystem.components.DaioStepper
import com.beckarby.daio.core.designsystem.components.DaioSwitch
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.academic.domain.model.CurriculumCourseStatus
import com.beckarby.daio.feature.academic.presentation.PensumUiState

@Composable
internal fun ManagePensumScreen(
    state: PensumUiState,
    onBackClick: () -> Unit,
    onAddSemester: (name: String, number: Int, projected: Boolean) -> Unit,
    onMoveProjectedSemester: (semesterId: String, moveUp: Boolean) -> Unit,
    onSaveCourse: (
        semesterId: String,
        code: String,
        name: String,
        credits: Int,
        isElective: Boolean,
        status: CurriculumCourseStatus,
        finalGrade: Double?,
        prerequisiteCodes: List<String>,
    ) -> Unit,
    onCycleCourseStatus: (courseId: String, nextStatus: CurriculumCourseStatus) -> Unit,
    onDeleteCourse: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semesters = state.overview?.semesters.orEmpty()
    var semName by remember { mutableStateOf("") }
    var semNumber by remember { mutableStateOf(semesters.size + 1) }
    var semProjected by remember { mutableStateOf(true) }

    var selectedSemesterId by remember(semesters) {
        mutableStateOf(semesters.firstOrNull()?.id ?: "")
    }
    var courseCode by remember { mutableStateOf("") }
    var courseName by remember { mutableStateOf("") }
    var courseCredits by remember { mutableStateOf(4) }
    var isElective by remember { mutableStateOf(false) }
    var courseStatus by remember { mutableStateOf(CurriculumCourseStatus.Pending) }
    var courseGradeText by remember { mutableStateOf("") }
    var prereqsText by remember { mutableStateOf("") }

    val s = DaioTheme.strings
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = s.manageCurriculumButton,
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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(DaioSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
            ) {
                // Add Semester
                item {
                    DaioCard(variant = DaioCardVariant.Filled) {
                        Text(s.tr("Agregar Semestre", "Add Semester"), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(DaioSpacing.sm))
                        DaioTextField(
                            value = semName,
                            onValueChange = { semName = it },
                            label = s.tr("Nombre del semestre", "Semester name"),
                            placeholder = s.tr("Ej. Semestre VI", "e.g. Semester VI"),
                        )
                        Spacer(Modifier.height(DaioSpacing.sm))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(s.tr("Número de semestre", "Semester number"))
                            DaioStepper(
                                value = semNumber,
                                onValueChange = { semNumber = it },
                                minValue = 1,
                                maxValue = 20,
                            )
                        }
                        DaioSwitch(
                            checked = semProjected,
                            onCheckedChange = { semProjected = it },
                            label = s.tr("Semestre proyectado (por cursar)", "Projected semester (upcoming)"),
                        )
                        Spacer(Modifier.height(DaioSpacing.sm))
                        DaioButton(
                            text = s.tr("Agregar Semestre", "Add Semester"),
                            onClick = {
                                if (semName.isNotBlank()) {
                                    onAddSemester(semName, semNumber, semProjected)
                                    semName = ""
                                    semNumber += 1
                                }
                            },
                            variant = DaioButtonVariant.Secondary,
                        )
                    }
                }

                // Add Course
                if (semesters.isNotEmpty()) {
                    item {
                        DaioCard(variant = DaioCardVariant.Filled) {
                            Text(s.tr("Agregar Materia al Pensum", "Add Course to Curriculum"), style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(DaioSpacing.sm))
                            val semOptions = semesters.map { it.id to it.name }
                            val currentSemLabel = semesters.firstOrNull { it.id == selectedSemesterId }?.name
                                ?: semesters.first().name
                            DaioSelect(
                                selectedLabel = currentSemLabel,
                                options = semOptions,
                                onOptionSelected = { selectedSemesterId = it },
                                label = s.tr("Semestre", "Semester"),
                            )
                            Spacer(Modifier.height(DaioSpacing.sm))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                            ) {
                                DaioTextField(
                                    value = courseCode,
                                    onValueChange = { courseCode = it.uppercase() },
                                    label = s.tr("Código", "Code"),
                                    placeholder = "INF-204",
                                    modifier = Modifier.weight(1f),
                                )
                                DaioStepper(
                                    value = courseCredits,
                                    onValueChange = { courseCredits = it },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(Modifier.height(DaioSpacing.sm))
                            DaioTextField(
                                value = courseName,
                                onValueChange = { courseName = it },
                                label = s.tr("Nombre de la materia", "Course name"),
                                placeholder = s.tr("Ej. Bases de Datos", "e.g. Databases"),
                            )
                            Spacer(Modifier.height(DaioSpacing.sm))
                            DaioTextField(
                                value = prereqsText,
                                onValueChange = { prereqsText = it.uppercase() },
                                label = s.tr("Prerrequisitos (códigos separados por coma)", "Prerequisites (comma-separated codes)"),
                                placeholder = s.tr("Ej. INF-101, MAT-101", "e.g. CS-101, MATH-101"),
                            )
                            Spacer(Modifier.height(DaioSpacing.sm))
                            DaioSelect(
                                selectedLabel = courseStatus.label,
                                options = CurriculumCourseStatus.entries.map { it to it.label },
                                onOptionSelected = { courseStatus = it },
                                label = s.tr("Estado", "Status"),
                            )
                            if (courseStatus == CurriculumCourseStatus.Approved) {
                                Spacer(Modifier.height(DaioSpacing.sm))
                                DaioTextField(
                                    value = courseGradeText,
                                    onValueChange = { courseGradeText = it },
                                    label = s.tr("Nota final (opcional)", "Final grade (optional)"),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                )
                            }
                            DaioSwitch(
                                checked = isElective,
                                onCheckedChange = { isElective = it },
                                label = s.tr("Es materia electiva", "Elective course"),
                            )
                            Spacer(Modifier.height(DaioSpacing.sm))
                            DaioButton(
                                text = s.tr("Guardar Materia en Pensum", "Save Course to Curriculum"),
                                onClick = {
                                    val targetSem = selectedSemesterId.ifBlank { semesters.first().id }
                                    if (courseCode.isNotBlank() && courseName.isNotBlank()) {
                                        onSaveCourse(
                                            targetSem,
                                            courseCode,
                                            courseName,
                                            courseCredits,
                                            isElective,
                                            courseStatus,
                                            courseGradeText.toDoubleOrNull(),
                                            prereqsText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                        )
                                        courseCode = ""
                                        courseName = ""
                                        prereqsText = ""
                                        courseGradeText = ""
                                    }
                                },
                                variant = DaioButtonVariant.Primary,
                            )
                        }
                    }
                }

                // Reorder Projected Semesters & Manage Courses
                items(semesters, key = { it.id }) { semester ->
                    DaioCard(variant = DaioCardVariant.Filled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = semester.name + if (semester.isProjected) " (Proyectado)" else "",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            if (semester.isProjected) {
                                Row {
                                    TextButton(onClick = { onMoveProjectedSemester(semester.id, true) }) {
                                        Text("↑")
                                    }
                                    TextButton(onClick = { onMoveProjectedSemester(semester.id, false) }) {
                                        Text("↓")
                                    }
                                }
                            }
                        }
                        semester.courses.forEach { course ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${course.code} · ${course.name}", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "${course.credits} HC · ${course.status.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        val next = when (course.status) {
                                            CurriculumCourseStatus.Pending -> CurriculumCourseStatus.InProgress
                                            CurriculumCourseStatus.InProgress -> CurriculumCourseStatus.Approved
                                            CurriculumCourseStatus.Approved -> CurriculumCourseStatus.Pending
                                        }
                                        onCycleCourseStatus(course.id, next)
                                    },
                                ) {
                                    Text(s.tr("Estado", "Status"))
                                }
                                IconButton(onClick = { onDeleteCourse(course.id) }) {
                                    Icon(DaioIcons.Delete, contentDescription = s.deleteSubjectContentDesc)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
