package com.beckarby.daio.feature.academic.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.feature.academic.domain.repository.AcademicRepository
import com.beckarby.daio.feature.academic.domain.repository.PensumRepository
import com.beckarby.daio.feature.academic.presentation.PensumViewModel
import com.beckarby.daio.feature.academic.presentation.SubjectDetailViewModel
import com.beckarby.daio.feature.academic.presentation.SubjectFormViewModel
import com.beckarby.daio.feature.academic.presentation.SubjectsViewModel
import com.beckarby.daio.feature.academic.ui.screens.ManagePensumScreen
import com.beckarby.daio.feature.academic.ui.screens.SubjectDetailScreen
import com.beckarby.daio.feature.academic.ui.screens.SubjectFormScreen
import com.beckarby.daio.feature.academic.ui.screens.SubjectsScreen

sealed interface AcademicDestination {
    data object List : AcademicDestination
    data object ManagePensum : AcademicDestination
    data class Detail(val subjectId: String) : AcademicDestination
    data class Form(val subjectId: String? = null) : AcademicDestination
}

/**
 * Self-contained academic flow exposed by `:feature:academic`.
 */
@Composable
fun AcademicFlow(
    userId: String,
    repository: AcademicRepository,
    pensumRepository: PensumRepository,
    activePeriodStore: ActivePeriodStore,
    onSubScreenChanged: (Boolean) -> Unit = {},
) {
    val backStack = remember { mutableStateListOf<AcademicDestination>(AcademicDestination.List) }
    val current = backStack.lastOrNull() ?: AcademicDestination.List
    val activePeriod by activePeriodStore.activePeriod.collectAsState()

    val pensumViewModel: PensumViewModel = viewModel(key = "pensum-$userId") {
        PensumViewModel(userId, pensumRepository, activePeriodStore)
    }

    LaunchedEffect(current) {
        onSubScreenChanged(current != AcademicDestination.List)
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    when (current) {
        AcademicDestination.List -> {
            val viewModel: SubjectsViewModel = viewModel(key = "subjects-$userId") {
                SubjectsViewModel(userId, repository, activePeriodStore)
            }
            val state by viewModel.uiState.collectAsState()
            val pensumState by pensumViewModel.uiState.collectAsState()
            val shareDialog by pensumViewModel.shareDialog.collectAsState()
            val importDialog by pensumViewModel.importDialog.collectAsState()

            SubjectsScreen(
                state = state,
                pensumState = pensumState,
                shareDialog = shareDialog,
                importDialog = importDialog,
                periodName = activePeriod?.name ?: "",
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onTabSelected = viewModel::onTabSelected,
                onAddSubjectClick = { backStack.add(AcademicDestination.Form()) },
                onSubjectClick = { subjectId -> backStack.add(AcademicDestination.Detail(subjectId)) },
                onEditSubjectClick = { subjectId -> backStack.add(AcademicDestination.Form(subjectId)) },
                onDeleteSubjectConfirm = viewModel::deleteSubject,
                onPensumFilterSelected = pensumViewModel::onFilterSelected,
                onToggleSemesterCollapsed = pensumViewModel::toggleSemesterCollapsed,
                onManagePensumClick = { backStack.add(AcademicDestination.ManagePensum) },
                onSharePensumClick = pensumViewModel::openShareDialog,
                onImportPensumClick = pensumViewModel::openImportDialog,
                onToggleShareEmails = pensumViewModel::toggleShareTeacherEmails,
                onDismissShare = pensumViewModel::dismissShareDialog,
                onImportJsonChange = pensumViewModel::onImportJsonChange,
                onConfirmImport = pensumViewModel::confirmImport,
                onDismissImport = pensumViewModel::dismissImportDialog,
            )
        }

        AcademicDestination.ManagePensum -> {
            val pensumState by pensumViewModel.uiState.collectAsState()
            ManagePensumScreen(
                state = pensumState,
                onBackClick = ::popBack,
                onAddSemester = pensumViewModel::addSemester,
                onMoveProjectedSemester = pensumViewModel::moveProjectedSemester,
                onSaveCourse = pensumViewModel::saveCourse,
                onCycleCourseStatus = { id, status -> pensumViewModel.updateCourseStatus(id, status, null) },
                onDeleteCourse = pensumViewModel::deleteCourse,
            )
        }

        is AcademicDestination.Detail -> {
            val viewModel: SubjectDetailViewModel = viewModel(key = "detail-${current.subjectId}") {
                SubjectDetailViewModel(userId, current.subjectId, repository, activePeriodStore)
            }
            val detail by viewModel.detailState.collectAsState()
            val dialog by viewModel.evaluationDialog.collectAsState()
            SubjectDetailScreen(
                detail = detail,
                evaluationDialog = dialog,
                onBackClick = ::popBack,
                onEditClick = { backStack.add(AcademicDestination.Form(current.subjectId)) },
                onAddEvaluationClick = viewModel::openAddEvaluationDialog,
                onEditEvaluationClick = viewModel::openEditEvaluationDialog,
                onDeleteEvaluationClick = viewModel::deleteEvaluation,
                onDialogUpdate = viewModel::updateEvaluationDialog,
                onDialogDismiss = viewModel::dismissEvaluationDialog,
                onDialogConfirm = viewModel::submitEvaluationDialog,
            )
        }

        is AcademicDestination.Form -> {
            val viewModel: SubjectFormViewModel = viewModel(key = "form-${current.subjectId ?: "new"}") {
                SubjectFormViewModel(userId, current.subjectId, repository, activePeriodStore)
            }
            val state by viewModel.state.collectAsState()
            LaunchedEffect(viewModel) {
                viewModel.savedEvents.collect {
                    popBack()
                }
            }
            SubjectFormScreen(
                state = state,
                onBackClick = ::popBack,
                onNameChange = viewModel::onNameChange,
                onCodeChange = viewModel::onCodeChange,
                onCreditsChange = viewModel::onCreditsChange,
                onClassroomChange = viewModel::onClassroomChange,
                onTeacherQueryChange = viewModel::onTeacherQueryChange,
                onTeacherSelected = viewModel::onTeacherSelected,
                onCreateNewTeacher = viewModel::onCreateNewTeacherFromQuery,
                onTeacherEmailChange = viewModel::onTeacherEmailChange,
                onToggleDay = viewModel::onToggleDay,
                onBlockStartTimeChange = viewModel::onBlockStartTimeChange,
                onBlockEndTimeChange = viewModel::onBlockEndTimeChange,
                onBlockTypeChange = viewModel::onBlockTypeChange,
                onBlockClassroomChange = viewModel::onBlockClassroomChange,
                onAddScheduleBlock = viewModel::addScheduleBlock,
                onRemoveScheduleBlock = viewModel::removeScheduleBlock,
                onGradingScaleSelected = viewModel::onGradingScaleSelected,
                onPassingGradeChange = viewModel::onPassingGradeChange,
                onLinkToCurriculumChange = viewModel::onLinkToCurriculumChange,
                onSaveClick = viewModel::save,
            )
        }
    }
}
