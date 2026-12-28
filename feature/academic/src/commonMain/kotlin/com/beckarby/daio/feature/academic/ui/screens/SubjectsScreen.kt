package com.beckarby.daio.feature.academic.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioDialog
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioFab
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioProgressBar
import com.beckarby.daio.core.designsystem.components.DaioSegmentedControl
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.academic.domain.model.CurriculumCourse
import com.beckarby.daio.feature.academic.presentation.ImportPensumDialogState
import com.beckarby.daio.feature.academic.presentation.PensumFilter
import com.beckarby.daio.feature.academic.presentation.PensumUiState
import com.beckarby.daio.feature.academic.presentation.SharePensumDialogState
import com.beckarby.daio.feature.academic.presentation.SubjectItemUi
import com.beckarby.daio.feature.academic.presentation.SubjectsUiState
import com.beckarby.daio.feature.academic.ui.components.SubjectCard

/**
 * 08_Materias (with Historial and Pensum tabs)
 */
@Composable
internal fun SubjectsScreen(
    state: SubjectsUiState,
    pensumState: PensumUiState,
    shareDialog: SharePensumDialogState?,
    importDialog: ImportPensumDialogState?,
    periodName: String,
    onSearchQueryChange: (String) -> Unit,
    onTabSelected: (Int) -> Unit,
    onAddSubjectClick: () -> Unit,
    onSubjectClick: (String) -> Unit,
    onEditSubjectClick: (String) -> Unit,
    onDeleteSubjectConfirm: (String) -> Unit,
    onPensumFilterSelected: (PensumFilter) -> Unit,
    onSelectCurriculum: (String) -> Unit,
    onCreateCurriculum: (String, String, String) -> Unit,
    onToggleSemesterCollapsed: (String) -> Unit,
    onPensumCourseClick: (CurriculumCourse) -> Unit = {},
    onManagePensumClick: () -> Unit,
    onOpenDocumentsClick: () -> Unit,
    onSharePensumClick: () -> Unit,
    onExportPensumPdfClick: (() -> Unit)? = null,
    isExportingPensumPdf: Boolean = false,
    onImportPensumClick: () -> Unit,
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
    var pendingDelete by remember { mutableStateOf<SubjectItemUi?>(null) }
    val strings = DaioTheme.strings

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (state.selectedTabIndex == 0) {
                DaioFab(
                    onClick = onAddSubjectClick,
                    contentDescription = "Nueva materia",
                )
            }
        },
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.padding(horizontal = DaioSpacing.lg, vertical = DaioSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                ) {
                    DaioSegmentedControl(
                        options = listOf(strings.currentSemesterTab, strings.historyTab, strings.pensumTab),
                        selectedIndex = state.selectedTabIndex,
                        onOptionSelected = onTabSelected,
                    )
                }

                when (state.selectedTabIndex) {
                    1 -> AcademicHistoryScreen(
                        state = pensumState,
                        modifier = Modifier.weight(1f),
                    )
                    2 -> PensumScreen(
                        state = pensumState,
                        shareDialog = shareDialog,
                        importDialog = importDialog,
                        onFilterSelected = onPensumFilterSelected,
                        onSelectCurriculum = onSelectCurriculum,
                        onCreateCurriculum = onCreateCurriculum,
                        onToggleSemesterCollapsed = onToggleSemesterCollapsed,
                        onCourseClick = onPensumCourseClick,
                        onManagePensumClick = onManagePensumClick,
                        onShareClick = onSharePensumClick,
                        onExportPdfClick = onExportPensumPdfClick,
                        isExportingPdf = isExportingPensumPdf,
                        onImportClick = onImportPensumClick,
                        remoteCatalog = remoteCatalog,
                        isLoadingCatalog = isLoadingCatalog,
                        onLoadRemoteCatalog = onLoadRemoteCatalog,
                        onImportRemoteCurriculum = onImportRemoteCurriculum,
                        onToggleShareEmails = onToggleShareEmails,
                        onDismissShare = onDismissShare,
                        onImportJsonChange = onImportJsonChange,
                        onConfirmImport = onConfirmImport,
                        onDismissImport = onDismissImport,
                        modifier = Modifier.weight(1f),
                    )
                    else -> BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        val useTwoColumns = maxWidth >= 700.dp
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = DaioSpacing.lg,
                                end = DaioSpacing.lg,
                                top = DaioSpacing.sm,
                                bottom = DaioSpacing.xxl * 2,
                            ),
                            verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                        ) {
                        item {
                            DaioCard(variant = DaioCardVariant.Filled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = strings.academicProgressTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    DaioStatusBadge(
                                        level = DaioStatusLevel.Info,
                                        label = periodName.ifBlank { strings.activePeriodFallback },
                                    )
                                }
                                Spacer(Modifier.height(DaioSpacing.md))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                                ) {
                                    DaioCard(
                                        modifier = Modifier.weight(1f),
                                        variant = DaioCardVariant.Outlined,
                                    ) {
                                        Text(
                                            text = strings.enrolledCreditsLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "${state.totalCredits}",
                                            style = MaterialTheme.typography.headlineMedium,
                                        )
                                    }
                                    DaioCard(
                                        modifier = Modifier.weight(1f),
                                        variant = DaioCardVariant.Outlined,
                                    ) {
                                        Text(
                                            text = strings.activeSubjectsLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "${state.subjects.size}",
                                            style = MaterialTheme.typography.headlineMedium,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(DaioSpacing.md))
                                DaioProgressBar(
                                    progress = if (state.subjects.isEmpty()) 0f else 1f,
                                    label = strings.periodLoadLabel,
                                    valueText = "${state.subjects.size} ${strings.subjectsSuffix}",
                                )
                                Spacer(Modifier.height(DaioSpacing.sm))
                                TextButton(onClick = onOpenDocumentsClick) {
                                    Icon(DaioIcons.Folder, contentDescription = null)
                                    Spacer(Modifier.padding(horizontal = DaioSpacing.xs))
                                    Text(strings.documentsAndNotesLabel)
                                }
                            }
                        }

                        item {
                            DaioTextField(
                                value = state.searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = strings.searchSubjectsPlaceholder,
                                leadingIcon = { Icon(DaioIcons.Search, contentDescription = null) },
                            )
                        }

                        if (state.subjects.isEmpty()) {
                            item {
                                DaioEmptyState(
                                    title = if (state.searchQuery.isBlank()) strings.noSubjectsTitle else strings.noResultsTitle,
                                    description = if (state.searchQuery.isBlank()) {
                                        "Agrega tu primera materia con docente y horario."
                                    } else {
                                        "Prueba con otro nombre, código o docente."
                                    },
                                    icon = { Icon(DaioIcons.BookOpen, contentDescription = null) },
                                    actionLabel = if (state.searchQuery.isBlank()) "Agregar materia" else null,
                                    onActionClick = if (state.searchQuery.isBlank()) onAddSubjectClick else null,
                                )
                            }
                        } else {
                            item {
                                Text(
                                    text = "${strings.activeSubjectsLabel} (${state.subjects.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            if (useTwoColumns) {
                                items(state.subjects.chunked(2), key = { row -> row.joinToString("-") { it.id } }) { pair ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem(),
                                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                                    ) {
                                        pair.forEach { subject ->
                                            SubjectCard(
                                                item = subject,
                                                onClick = { onSubjectClick(subject.id) },
                                                onEditClick = { onEditSubjectClick(subject.id) },
                                                onDeleteClick = { pendingDelete = subject },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        if (pair.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                items(state.subjects, key = { it.id }) { subject ->
                                    SubjectCard(
                                        item = subject,
                                        onClick = { onSubjectClick(subject.id) },
                                        onEditClick = { onEditSubjectClick(subject.id) },
                                        onDeleteClick = { pendingDelete = subject },
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        DaioDialog(
            title = "Eliminar materia",
            message = "¿Seguro que deseas eliminar ${target.name}? También se eliminarán su horario y evaluaciones.",
            confirmLabel = "Eliminar",
            dismissLabel = "Cancelar",
            isDestructive = true,
            onConfirm = {
                onDeleteSubjectConfirm(target.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}
