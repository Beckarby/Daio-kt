package com.beckarby.daio.feature.academic.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioFilterChip
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioProgressBar
import com.beckarby.daio.core.designsystem.components.DaioStatCard
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioSwitch
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.feature.academic.domain.model.CurriculumCourseStatus
import com.beckarby.daio.feature.academic.presentation.ImportPensumDialogState
import com.beckarby.daio.feature.academic.presentation.PensumFilter
import com.beckarby.daio.feature.academic.presentation.PensumUiState
import com.beckarby.daio.feature.academic.presentation.SharePensumDialogState

/**
 * 11_Pensum_academico
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PensumScreen(
    state: PensumUiState,
    shareDialog: SharePensumDialogState?,
    importDialog: ImportPensumDialogState?,
    onFilterSelected: (PensumFilter) -> Unit,
    onToggleSemesterCollapsed: (String) -> Unit,
    onManagePensumClick: () -> Unit,
    onShareClick: () -> Unit,
    onImportClick: () -> Unit,
    onToggleShareEmails: (Boolean) -> Unit,
    onDismissShare: () -> Unit,
    onImportJsonChange: (String) -> Unit,
    onConfirmImport: () -> Unit,
    onDismissImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val overview = state.overview

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(DaioSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                ) {
                    Text(
                        text = "Malla Curricular",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    if (overview != null) {
                        DaioStatusBadge(DaioStatusLevel.Neutral, overview.curriculumName)
                    }
                }
                Row {
                    IconButton(onClick = onShareClick) {
                        Icon(DaioIcons.Share, contentDescription = "Compartir pensum")
                    }
                }
            }
        }

        if (overview != null) {
            item {
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(
                        text = "PLAN DE ESTUDIOS · ${overview.semesters.size} SEMESTRES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = overview.programName,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioProgressBar(
                        progress = (state.progress.progressPercent / 100.0).toFloat().coerceIn(0f, 1f),
                        label = "${state.progress.progressPercent.toInt()}% de Avance",
                        valueText = "${state.progress.approvedCredits} de ${state.progress.totalCredits} Créditos",
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                    ) {
                        DaioStatCard(
                            label = "Créd. Aprobados",
                            value = "${state.progress.approvedCredits}",
                            modifier = Modifier.weight(1f),
                            variant = DaioCardVariant.Outlined,
                        )
                        DaioStatCard(
                            label = "Créd. En Curso",
                            value = "${state.progress.inProgressCredits}",
                            modifier = Modifier.weight(1f),
                            variant = DaioCardVariant.Outlined,
                        )
                        DaioStatCard(
                            label = "Total Créd.",
                            value = "${state.progress.totalCredits}",
                            modifier = Modifier.weight(1f),
                            variant = DaioCardVariant.Outlined,
                        )
                    }
                }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
            ) {
                PensumFilter.entries.forEach { filter ->
                    DaioFilterChip(
                        label = filter.label,
                        selected = state.filter == filter,
                        onClick = { onFilterSelected(filter) },
                    )
                }
            }
        }

        if (state.filteredSemesters.isEmpty()) {
            item {
                DaioEmptyState(
                    title = "Tu pensum aún está vacío",
                    description = "Agrega semestres y materias en Gestionar malla o importa un pensum compartido.",
                    icon = { Icon(DaioIcons.BookOpen, contentDescription = null) },
                )
            }
        } else {
            items(state.filteredSemesters, key = { it.id }) { semester ->
                val isCollapsed = semester.id in state.collapsedSemesterIds
                val semCredits = semester.courses.sumOf { it.credits }

                DaioCard(variant = DaioCardVariant.Filled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleSemesterCollapsed(semester.id) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = semester.name + if (semester.isProjected) " (Proyectado)" else "",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "${semester.courses.size} materias · $semCredits Créditos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DaioStatusBadge(
                                level = if (semester.isProjected) DaioStatusLevel.Neutral else DaioStatusLevel.Success,
                                label = "$semCredits Créd.",
                            )
                            Spacer(Modifier.width(DaioSpacing.xs))
                            Text(if (isCollapsed) "▸" else "▾")
                        }
                    }

                    if (!isCollapsed && semester.courses.isNotEmpty()) {
                        Spacer(Modifier.height(DaioSpacing.md))
                        Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                            semester.courses.forEach { course ->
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
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = course.code.take(3),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(DaioSpacing.md))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${course.name} (${course.code})",
                                                style = MaterialTheme.typography.titleSmall,
                                            )
                                            val prels = if (course.prerequisiteCodes.isEmpty()) {
                                                "Sin prerrequisitos"
                                            } else {
                                                "Prerr: ${course.prerequisiteCodes.joinToString(", ")}"
                                            }
                                            val electiveTag = if (course.isElective) " · Electiva" else ""
                                            Text(
                                                text = "$prels · ${course.credits} Cr.$electiveTag",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.width(DaioSpacing.sm))
                                        DaioStatusBadge(
                                            level = when (course.status) {
                                                CurriculumCourseStatus.Approved -> DaioStatusLevel.Success
                                                CurriculumCourseStatus.InProgress -> DaioStatusLevel.Info
                                                CurriculumCourseStatus.Pending -> DaioStatusLevel.Neutral
                                            },
                                            label = course.status.label,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            DaioButton(
                text = "Gestionar Malla",
                onClick = onManagePensumClick,
                variant = DaioButtonVariant.Primary,
            )
            Spacer(Modifier.height(DaioSpacing.sm))
            DaioButton(
                text = "Importar Pensum",
                onClick = onImportClick,
                variant = DaioButtonVariant.Secondary,
            )
        }
    }

    if (shareDialog != null) {
        AlertDialog(
            onDismissRequest = onDismissShare,
            title = { Text("Compartir Pensum") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                ) {
                    Text(
                        text = "Código de snapshot: ${shareDialog.shareCode}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "No incluye tus notas, estados privados, tareas ni eventos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DaioSwitch(
                        checked = shareDialog.includeTeacherEmails,
                        onCheckedChange = onToggleShareEmails,
                        label = "Incluir correos de docentes",
                    )
                    DaioTextField(
                        value = shareDialog.encodedJson,
                        onValueChange = {},
                        readOnly = true,
                        label = "Snapshot JSON (copia para compartir)",
                        singleLine = false,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissShare) { Text("Cerrar") }
            },
        )
    }

    if (importDialog != null) {
        AlertDialog(
            onDismissRequest = onDismissImport,
            title = { Text("Importar Pensum") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                ) {
                    DaioTextField(
                        value = importDialog.rawJson,
                        onValueChange = onImportJsonChange,
                        label = "Pega el JSON del pensum",
                        placeholder = "{\"schemaVersion\":1,...}",
                        errorText = importDialog.error,
                        singleLine = false,
                    )
                    importDialog.previewSnapshot?.let { snap ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Column(modifier = Modifier.padding(DaioSpacing.md)) {
                                Text(
                                    text = "Vista previa: ${snap.programName}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "${snap.semesters.size} semestres · ${snap.semesters.sumOf { it.courses.size }} materias · ${snap.teachers.size} docentes",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmImport,
                    enabled = importDialog.previewSnapshot != null,
                ) {
                    Text("Importar copia")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissImport) { Text("Cancelar") }
            },
        )
    }
}
