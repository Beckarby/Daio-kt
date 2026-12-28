package com.beckarby.daio.feature.academic.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioProgressBar
import com.beckarby.daio.core.designsystem.components.DaioSegmentedControl
import com.beckarby.daio.core.designsystem.components.DaioSelect
import com.beckarby.daio.core.designsystem.components.DaioStatCard
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioSubSectionLabel
import com.beckarby.daio.core.designsystem.components.DaioSwitch
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.academic.domain.model.CurriculumCourse
import com.beckarby.daio.feature.academic.domain.model.CurriculumCourseStatus
import com.beckarby.daio.feature.academic.domain.model.GradingScale
import com.beckarby.daio.feature.academic.presentation.ImportPensumDialogState
import com.beckarby.daio.feature.academic.presentation.PensumFilter
import com.beckarby.daio.feature.academic.presentation.PensumUiState
import com.beckarby.daio.feature.academic.presentation.SharePensumDialogState

data class RemoteCatalogItemUi(
    val curriculumId: String,
    val institutionName: String,
    val programName: String,
    val institutionId: String? = null,
    val programId: String? = null,
    val institutionProgramId: String? = null,
)

/**
 * 11_Pensum_academico
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PensumScreen(
    state: PensumUiState,
    shareDialog: SharePensumDialogState?,
    importDialog: ImportPensumDialogState?,
    onFilterSelected: (PensumFilter) -> Unit,
    onSelectCurriculum: (String) -> Unit,
    onCreateCurriculum: (programName: String, curriculumName: String, institutionName: String) -> Unit,
    onToggleSemesterCollapsed: (String) -> Unit,
    onCourseClick: (CurriculumCourse) -> Unit = {},
    onManagePensumClick: () -> Unit,
    onShareClick: () -> Unit,
    onExportPdfClick: (() -> Unit)? = null,
    isExportingPdf: Boolean = false,
    onImportClick: () -> Unit,
    remoteCatalog: List<RemoteCatalogItemUi> = emptyList(),
    isLoadingCatalog: Boolean = false,
    onLoadRemoteCatalog: (() -> Unit)? = null,
    onImportRemoteCurriculum: ((RemoteCatalogItemUi) -> Unit)? = null,
    onToggleShareEmails: (Boolean) -> Unit,
    onDismissShare: () -> Unit,
    onImportJsonChange: (String) -> Unit,
    onConfirmImport: () -> Unit,
    onDismissImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val overview = state.overview
    val strings = DaioTheme.strings
    val haptic = LocalHapticFeedback.current
    var showNewPensumDialog by remember { mutableStateOf(false) }
    var showCatalogDialog by remember { mutableStateOf(false) }
    var newInstitutionName by remember { mutableStateOf("") }
    var newProgramName by remember { mutableStateOf("") }
    var newCurriculumName by remember { mutableStateOf("") }
    var newGradingScale by remember { mutableStateOf(GradingScale.Scale20) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(DaioSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                    ) {
                        Text(
                            text = strings.curriculumGridTitle,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                        )
                        if (overview != null) {
                            DaioStatusBadge(DaioStatusLevel.Neutral, overview.curriculumName)
                        }
                    }
                    IconButton(onClick = onShareClick) {
                        Icon(DaioIcons.Share, contentDescription = strings.sharePensumTitle)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DaioSpacing.xs, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onLoadRemoteCatalog != null) {
                        TextButton(
                            onClick = {
                                showCatalogDialog = true
                                onLoadRemoteCatalog()
                            },
                        ) {
                            Text(strings.remoteCatalogLabel, maxLines = 1, softWrap = false)
                        }
                    }
                    TextButton(onClick = { showNewPensumDialog = true }) {
                        Text(strings.newShortButton, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        if (state.curricula.size > 1 && overview != null) {
            item {
                DaioSelect(
                    selectedLabel = "${overview.programName} (${overview.curriculumName})",
                    options = state.curricula.map { it.id to "${it.programName} (${it.name})" },
                    onOptionSelected = onSelectCurriculum,
                    label = strings.activePensumLabel,
                )
            }
        }

        if (overview != null) {
            item {
                DaioCard(variant = DaioCardVariant.Filled) {
                    DaioSubSectionLabel(
                        text = "${strings.activePensumLabel} · ${overview.semesters.size} semestres",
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                    ) {
                        val statPadding = PaddingValues(horizontal = DaioSpacing.sm, vertical = DaioSpacing.md)
                        DaioStatCard(
                            label = strings.approvedHcLabel,
                            value = "${state.progress.approvedCredits}",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            variant = DaioCardVariant.Outlined,
                            contentPadding = statPadding,
                            labelMinLines = 2,
                            labelMaxLines = 2,
                        )
                        DaioStatCard(
                            label = strings.inProgressHcLabel,
                            value = "${state.progress.inProgressCredits}",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            variant = DaioCardVariant.Outlined,
                            contentPadding = statPadding,
                            labelMinLines = 2,
                            labelMaxLines = 2,
                        )
                        DaioStatCard(
                            label = strings.totalHcLabel,
                            value = "${state.progress.totalCredits}",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            variant = DaioCardVariant.Outlined,
                            contentPadding = statPadding,
                            labelMinLines = 2,
                            labelMaxLines = 2,
                        )
                    }
                }
            }
        }

        item {
            val filters = PensumFilter.entries
            val filterLabels = filters.map { filter ->
                when (filter) {
                    PensumFilter.All -> strings.filterAllLabel
                    PensumFilter.Approved -> strings.filterApprovedLabel
                    PensumFilter.InProgress -> strings.filterInProgressLabel
                    PensumFilter.Pending -> strings.filterPendingLabel
                }
            }
            DaioSegmentedControl(
                options = filterLabels,
                selectedIndex = filters.indexOf(state.filter).coerceAtLeast(0),
                onOptionSelected = { idx -> onFilterSelected(filters[idx]) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.filteredSemesters.isEmpty()) {
            item {
                DaioEmptyState(
                    title = strings.tr("Tu pensum aún está vacío", "Your curriculum is still empty"),
                    description = strings.tr(
                        "Agrega semestres y materias en Gestionar malla o importa un pensum compartido.",
                        "Add semesters and courses in Manage Curriculum or import a shared one.",
                    ),
                    icon = { Icon(DaioIcons.BookOpen, contentDescription = null) },
                )
            }
        } else {
            items(state.filteredSemesters, key = { it.id }) { semester ->
                val isCollapsed = semester.id in state.collapsedSemesterIds
                val semCredits = semester.courses.sumOf { it.credits }
                val chevronRotation by animateFloatAsState(
                    targetValue = if (isCollapsed) -90f else 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "semesterChevron",
                )

                DaioCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        ),
                    variant = DaioCardVariant.Filled,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleSemesterCollapsed(semester.id)
                            },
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
                                label = "$semCredits HC",
                            )
                            Spacer(Modifier.width(DaioSpacing.xs))
                            Text(
                                text = "▾",
                                modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = !isCollapsed && semester.courses.isNotEmpty(),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Column(
                            modifier = Modifier.padding(top = DaioSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                        ) {
                            semester.courses.forEach { course ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onCourseClick(course) },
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
                                                text = "$prels · ${course.credits} HC$electiveTag",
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
                text = strings.manageCurriculumButton,
                onClick = onManagePensumClick,
                variant = DaioButtonVariant.Primary,
            )
            Spacer(Modifier.height(DaioSpacing.sm))
            DaioButton(
                text = strings.importPensumButton,
                onClick = onImportClick,
                variant = DaioButtonVariant.Secondary,
            )
        }
    }

    if (shareDialog != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissShare,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = DaioSpacing.lg)
                    .padding(bottom = DaioSpacing.lg)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
            ) {
                Text(
                    text = strings.sharePensumTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "${strings.tr("Código para compartir", "Share code")}: ${shareDialog.shareCode}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = strings.tr(
                        "No incluye tus notas, estados privados, tareas ni eventos.",
                        "Does not include your grades, private statuses, tasks, or events.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DaioSwitch(
                    checked = shareDialog.includeTeacherEmails,
                    onCheckedChange = onToggleShareEmails,
                    label = strings.tr("Incluir correos de docentes", "Include teacher emails"),
                )
                DaioTextField(
                    value = shareDialog.encodedJson,
                    onValueChange = {},
                    readOnly = true,
                    label = strings.tr("JSON para compartir (cópialo y envíalo)", "Shareable JSON (copy and send)"),
                    singleLine = false,
                )
                if (onExportPdfClick != null) {
                    DaioButton(
                        text = if (isExportingPdf) strings.tr("Generando PDF...", "Generating PDF...") else strings.tr("Exportar pensum PDF", "Export curriculum PDF"),
                        onClick = onExportPdfClick,
                        variant = DaioButtonVariant.Secondary,
                        enabled = !isExportingPdf,
                    )
                }
                DaioButton(
                    text = strings.closeLabel,
                    onClick = onDismissShare,
                    variant = DaioButtonVariant.Primary,
                )
            }
        }
    }

    if (importDialog != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissImport,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = DaioSpacing.lg)
                    .padding(bottom = DaioSpacing.lg)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
            ) {
                Text(
                    text = strings.importPensumTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                ) {
                    DaioButton(
                        text = strings.cancelLabel,
                        onClick = onDismissImport,
                        variant = DaioButtonVariant.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                    DaioButton(
                        text = strings.importPensumButton,
                        onClick = onConfirmImport,
                        enabled = importDialog.previewSnapshot != null,
                        variant = DaioButtonVariant.Primary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showNewPensumDialog) {
        AlertDialog(
            onDismissRequest = { showNewPensumDialog = false },
            title = { Text("Nuevo Pensum") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                    DaioTextField(
                        value = newInstitutionName,
                        onValueChange = { newInstitutionName = it },
                        label = "Institución o universidad",
                        placeholder = "Ej. URU, UCV, LUZ",
                    )
                    DaioTextField(
                        value = newProgramName,
                        onValueChange = { newProgramName = it },
                        label = "Carrera o programa",
                        placeholder = "Ej. Ingeniería en Computación",
                    )
                    DaioTextField(
                        value = newCurriculumName,
                        onValueChange = { newCurriculumName = it },
                        label = "Nombre del pensum",
                        placeholder = "Ej. Pensum 2026",
                    )
                    DaioSelect(
                        selectedLabel = newGradingScale.displayName,
                        options = GradingScale.entries.map { it to it.displayName },
                        onOptionSelected = { newGradingScale = it },
                        label = "Sistema de calificación",
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newInstitutionName.isNotBlank() && newProgramName.isNotBlank() && newCurriculumName.isNotBlank()) {
                            onCreateCurriculum(newProgramName, newCurriculumName, newInstitutionName)
                            newInstitutionName = ""
                            newProgramName = ""
                            newCurriculumName = ""
                            showNewPensumDialog = false
                        }
                    },
                ) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showNewPensumDialog = false }) { Text("Cancelar") }
            },
        )
    }

    if (showCatalogDialog && onLoadRemoteCatalog != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCatalogDialog = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = DaioSpacing.lg)
                    .padding(bottom = DaioSpacing.lg)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
            ) {
                Text(
                    text = strings.remoteCatalogLabel,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                when {
                    isLoadingCatalog -> Text(
                        text = strings.tr("Cargando pensums disponibles...", "Loading available curricula..."),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    remoteCatalog.isEmpty() -> Text(
                        text = strings.tr(
                            "No hay pensums cargados en el servidor todavía.",
                            "No curricula available on the server yet.",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> remoteCatalog.forEach { item ->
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.programName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = item.institutionName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        showCatalogDialog = false
                                        onImportRemoteCurriculum?.invoke(item)
                                    },
                                ) {
                                    Text(strings.importPensumButton)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(DaioSpacing.xs))
                DaioButton(
                    text = strings.closeLabel,
                    onClick = { showCatalogDialog = false },
                    variant = DaioButtonVariant.Secondary,
                )
            }
        }
    }
}
