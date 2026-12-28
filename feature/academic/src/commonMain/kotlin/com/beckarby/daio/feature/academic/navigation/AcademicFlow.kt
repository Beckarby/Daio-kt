package com.beckarby.daio.feature.academic.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.beckarby.daio.core.common.AppResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.designsystem.theme.daioSlideSpec
import com.beckarby.daio.core.platform.ConnectivityMonitor
import com.beckarby.daio.feature.academic.domain.model.CurriculumCourse
import com.beckarby.daio.feature.academic.domain.model.GradingScale
import com.beckarby.daio.feature.academic.domain.repository.AcademicRepository
import com.beckarby.daio.feature.academic.domain.repository.DocumentRepository
import com.beckarby.daio.feature.academic.domain.repository.PensumRepository
import com.beckarby.daio.feature.academic.domain.repository.SaveSubjectInput
import com.beckarby.daio.feature.academic.presentation.DocumentsViewModel
import com.beckarby.daio.feature.academic.presentation.PensumViewModel
import com.beckarby.daio.feature.academic.presentation.SubjectDetailViewModel
import com.beckarby.daio.feature.academic.presentation.SubjectFormViewModel
import com.beckarby.daio.feature.academic.presentation.SubjectsViewModel
import com.beckarby.daio.feature.academic.ui.screens.DocumentViewerScreen
import com.beckarby.daio.feature.academic.ui.screens.DocumentsScreen
import com.beckarby.daio.feature.academic.ui.screens.ManagePensumScreen
import com.beckarby.daio.feature.academic.ui.screens.RemoteCatalogItemUi
import com.beckarby.daio.feature.academic.ui.screens.SubjectDetailScreen
import com.beckarby.daio.feature.academic.ui.screens.SubjectFormScreen
import com.beckarby.daio.feature.academic.ui.screens.SubjectsScreen

sealed interface AcademicDestination {
    data object List : AcademicDestination
    data object ManagePensum : AcademicDestination
    data class Documents(val initialSubjectId: String? = null) : AcademicDestination
    data class DocumentViewer(val documentId: String) : AcademicDestination
    data class Detail(val subjectId: String) : AcademicDestination
    data class Form(val subjectId: String? = null, val nonce: Int = 0) : AcademicDestination
}

/**
 * Self-contained academic flow exposed by `:feature:academic`.
 */
@Composable
fun AcademicFlow(
    userId: String,
    repository: AcademicRepository,
    pensumRepository: PensumRepository,
    documentRepository: DocumentRepository,
    connectivityMonitor: ConnectivityMonitor,
    activePeriodStore: ActivePeriodStore,
    openSubjectDetailId: String? = null,
    onSubjectDetailConsumed: () -> Unit = {},
    onBackFromInitialDetail: (() -> Unit)? = null,
    onExportSubjectPdf: (suspend (subjectId: String, subjectName: String) -> String?)? = null,
    onExportProgramPdf: (suspend (curriculumId: String, programName: String) -> String?)? = null,
    onShareSubject: (suspend (subjectId: String, toUsername: String) -> String?)? = null,
    onShareDocument: (suspend (documentId: String, toUsername: String) -> String?)? = null,
    onLoadRemoteCatalog: (suspend () -> Pair<List<RemoteCatalogItemUi>, String?>)? = null,
    onImportRemoteCurriculum: (suspend (RemoteCatalogItemUi) -> Pair<String?, String?>)? = null,
    onSubScreenChanged: (Boolean) -> Unit = {},
) {
    val flowScope = rememberCoroutineScope()
    var isExportingPdf by remember { mutableStateOf(false) }
    var pdfExportFeedback by remember { mutableStateOf<String?>(null) }
    var pendingPensumCourse by remember { mutableStateOf<CurriculumCourse?>(null) }
    var remoteCatalog by remember { mutableStateOf<List<RemoteCatalogItemUi>>(emptyList()) }
    var isLoadingCatalog by remember { mutableStateOf(false) }
    val backStack = remember(userId, openSubjectDetailId, onBackFromInitialDetail) {
        if (openSubjectDetailId != null && onBackFromInitialDetail != null) {
            mutableStateListOf<AcademicDestination>(AcademicDestination.Detail(openSubjectDetailId))
        } else {
            mutableStateListOf<AcademicDestination>(AcademicDestination.List)
        }
    }
    var formNonce by remember(userId) { mutableStateOf(0) }
    val current = backStack.lastOrNull() ?: AcademicDestination.List
    val activePeriod by activePeriodStore.activePeriod.collectAsState()

    LaunchedEffect(openSubjectDetailId) {
        if (openSubjectDetailId != null && onBackFromInitialDetail == null) {
            backStack.clear()
            backStack.add(AcademicDestination.List)
            backStack.add(AcademicDestination.Detail(openSubjectDetailId))
            onSubjectDetailConsumed()
        }
    }

    val pensumViewModel: PensumViewModel = viewModel(key = "pensum-$userId") {
        PensumViewModel(userId, pensumRepository, activePeriodStore)
    }

    LaunchedEffect(current) {
        onSubScreenChanged(current != AcademicDestination.List)
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else if (onBackFromInitialDetail != null) {
            onBackFromInitialDetail()
        }
    }

    AnimatedContent(
        targetState = current,
        transitionSpec = {
            daioSlideSpec(isForward = targetState !is AcademicDestination.List)
        },
        label = "AcademicFlowTransition",
    ) { dest ->
    when (dest) {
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
                onAddSubjectClick = {
                    formNonce += 1
                    backStack.add(AcademicDestination.Form(subjectId = null, nonce = formNonce))
                },
                onSubjectClick = { subjectId -> backStack.add(AcademicDestination.Detail(subjectId)) },
                onEditSubjectClick = { subjectId ->
                    formNonce += 1
                    backStack.add(AcademicDestination.Form(subjectId = subjectId, nonce = formNonce))
                },
                onDeleteSubjectConfirm = viewModel::deleteSubject,
                onPensumFilterSelected = pensumViewModel::onFilterSelected,
                onSelectCurriculum = pensumViewModel::selectCurriculum,
                onCreateCurriculum = pensumViewModel::createCurriculum,
                onToggleSemesterCollapsed = pensumViewModel::toggleSemesterCollapsed,
                onPensumCourseClick = { course ->
                    flowScope.launch {
                        val allSubjects = repository.observeAllSubjects(userId).first()
                        val currentPeriodId = activePeriod?.id
                        val normalizedCode = course.code.trim()
                        val normalizedName = course.name.trim()
                        val matched = allSubjects
                            .sortedByDescending { it.periodId == currentPeriodId }
                            .firstOrNull { subj ->
                                (normalizedCode.isNotBlank() && subj.code.trim().equals(normalizedCode, ignoreCase = true)) ||
                                    subj.name.trim().equals(normalizedName, ignoreCase = true)
                            }
                        if (matched != null) {
                            backStack.add(AcademicDestination.Detail(matched.id))
                        } else {
                            pendingPensumCourse = course
                        }
                    }
                },
                onManagePensumClick = { backStack.add(AcademicDestination.ManagePensum) },
                onOpenDocumentsClick = { backStack.add(AcademicDestination.Documents(null)) },
                onSharePensumClick = pensumViewModel::openShareDialog,
                onExportPensumPdfClick = onExportProgramPdf?.let { export ->
                    {
                        val overview = pensumState.overview
                        if (overview != null && !isExportingPdf) {
                            isExportingPdf = true
                            flowScope.launch {
                                val err = export(overview.curriculumId, overview.programName)
                                isExportingPdf = false
                                if (err != null) pdfExportFeedback = err
                            }
                        }
                    }
                },
                isExportingPensumPdf = isExportingPdf,
                onImportPensumClick = pensumViewModel::openImportDialog,
                remoteCatalog = remoteCatalog,
                isLoadingCatalog = isLoadingCatalog,
                onLoadRemoteCatalog = onLoadRemoteCatalog?.let { loader ->
                    {
                        if (!isLoadingCatalog) {
                            isLoadingCatalog = true
                            flowScope.launch {
                                val (items, err) = loader()
                                remoteCatalog = items
                                isLoadingCatalog = false
                                if (err != null) pdfExportFeedback = err
                            }
                        }
                    }
                },
                onImportRemoteCurriculum = onImportRemoteCurriculum?.let { importer ->
                    { item ->
                        flowScope.launch {
                            isLoadingCatalog = true
                            val (importedId, err) = importer(item)
                            isLoadingCatalog = false
                            if (importedId != null) {
                                pensumViewModel.selectCurriculum(importedId)
                                pdfExportFeedback = "Pensum importado correctamente."
                            } else if (err != null) {
                                pdfExportFeedback = err
                            }
                        }
                    }
                },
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

        is AcademicDestination.Documents -> {
            val viewModel: DocumentsViewModel = viewModel(key = "docs-$userId-${dest.initialSubjectId ?: "all"}") {
                DocumentsViewModel(
                    userId = userId,
                    documentRepository = documentRepository,
                    academicRepository = repository,
                    activePeriodStore = activePeriodStore,
                    connectivityMonitor = connectivityMonitor,
                    initialSubjectId = dest.initialSubjectId,
                )
            }
            val state by viewModel.uiState.collectAsState()
            val uploadDialog by viewModel.uploadDialog.collectAsState()
            DocumentsScreen(
                state = state,
                uploadDialog = uploadDialog,
                onBackClick = ::popBack,
                onSubjectSelected = viewModel::selectSubject,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onCategorySelected = viewModel::selectCategory,
                onSortOrderSelected = viewModel::selectSortOrder,
                onOpenUploadDialog = { source -> viewModel.openUploadDialog(source) },
                onOpenViewer = { docId -> backStack.add(AcademicDestination.DocumentViewer(docId)) },
                onShareDocument = viewModel::shareDocument,
                onRetrySingleUpload = viewModel::retrySingleUpload,
                onRetryQueue = viewModel::retryQueue,
                onDeleteDocument = viewModel::deleteDocument,
                onDismissStatusMessage = viewModel::dismissStatusMessage,
                onUploadDialogUpdate = viewModel::updateUploadDialog,
                onUploadDialogConfirm = viewModel::confirmUpload,
                onUploadDialogDismiss = viewModel::dismissUploadDialog,
                onLocalFilePicked = viewModel::applyPickedFile,
            )
        }

        is AcademicDestination.DocumentViewer -> {
            val viewModel: DocumentsViewModel = viewModel(key = "docs-$userId-viewer") {
                DocumentsViewModel(
                    userId = userId,
                    documentRepository = documentRepository,
                    academicRepository = repository,
                    activePeriodStore = activePeriodStore,
                    connectivityMonitor = connectivityMonitor,
                    initialSubjectId = null,
                )
            }
            val state by viewModel.uiState.collectAsState()
            val document = state.documents.firstOrNull { it.id == dest.documentId }
            val subjectName = document?.subjectId?.let { sid ->
                state.subjectOptions.firstOrNull { it.id == sid }?.label
            }
            DocumentViewerScreen(
                document = document,
                subjectName = subjectName,
                statusMessage = state.statusMessage,
                onDismissStatusMessage = viewModel::dismissStatusMessage,
                onBackClick = ::popBack,
                onOpenFileClick = { document?.let { viewModel.openDocument(it) } },
                onShareClick = { document?.let { viewModel.shareDocument(it) } },
                onShareToDaioUserClick = if (document != null && onShareDocument != null) {
                    { toEmail ->
                        flowScope.launch {
                            pdfExportFeedback = onShareDocument(document.id, toEmail)
                        }
                    }
                } else {
                    null
                },
                onRetryUploadClick = { document?.let { viewModel.retrySingleUpload(it.id) } },
                onDeleteClick = {
                    document?.let {
                        viewModel.deleteDocument(it.id)
                        popBack()
                    }
                },
            )
        }

        is AcademicDestination.Detail -> {
            val viewModel: SubjectDetailViewModel = viewModel(key = "detail-$userId-${dest.subjectId}") {
                SubjectDetailViewModel(userId, dest.subjectId, repository, activePeriodStore)
            }
            val detail by viewModel.detailState.collectAsState()
            val dialog by viewModel.evaluationDialog.collectAsState()
            SubjectDetailScreen(
                detail = detail,
                evaluationDialog = dialog,
                onBackClick = ::popBack,
                onEditClick = {
                    formNonce += 1
                    backStack.add(AcademicDestination.Form(subjectId = dest.subjectId, nonce = formNonce))
                },
                onOpenDocumentsClick = { backStack.add(AcademicDestination.Documents(dest.subjectId)) },
                onExportPdfClick = onExportSubjectPdf?.let { export ->
                    {
                        if (!isExportingPdf) {
                            isExportingPdf = true
                            flowScope.launch {
                                val err = export(dest.subjectId, detail?.name ?: "materia")
                                isExportingPdf = false
                                if (err != null) pdfExportFeedback = err
                            }
                        }
                    }
                },
                isExportingPdf = isExportingPdf,
                onShareSubjectClick = onShareSubject?.let { share ->
                    { toUsername ->
                        flowScope.launch {
                            pdfExportFeedback = share(dest.subjectId, toUsername)
                        }
                    }
                },
                onAddEvaluationClick = viewModel::openAddEvaluationDialog,
                onEditEvaluationClick = viewModel::openEditEvaluationDialog,
                onDeleteEvaluationClick = viewModel::deleteEvaluation,
                onDialogUpdate = viewModel::updateEvaluationDialog,
                onDialogDismiss = viewModel::dismissEvaluationDialog,
                onDialogConfirm = viewModel::submitEvaluationDialog,
            )
        }

        is AcademicDestination.Form -> {
            val formKey = "form-$userId-${dest.subjectId ?: "new"}-${dest.nonce}"
            val viewModel: SubjectFormViewModel = viewModel(key = formKey) {
                SubjectFormViewModel(userId, dest.subjectId, repository, activePeriodStore)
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

    val unenrolledCourse = pendingPensumCourse
    if (unenrolledCourse != null) {
        val prels = if (unenrolledCourse.prerequisiteCodes.isEmpty()) {
            "Sin prerrequisitos"
        } else {
            unenrolledCourse.prerequisiteCodes.joinToString(", ")
        }
        val teacherLine = unenrolledCourse.teacher?.name?.takeIf { it.isNotBlank() }?.let { "\nDocente: $it" } ?: ""
        val gradeLine = unenrolledCourse.finalGrade?.let { "\nNota final: $it" } ?: ""
        AlertDialog(
            onDismissRequest = { pendingPensumCourse = null },
            title = { Text("${unenrolledCourse.name} (${unenrolledCourse.code})") },
            text = {
                Text(
                    "Créditos: ${unenrolledCourse.credits} HC\n" +
                        "Estado: ${unenrolledCourse.status.label}\n" +
                        "Prerrequisitos: $prels$teacherLine$gradeLine\n\n" +
                        "Esta materia aún no está inscrita en tu período actual. ¿Deseas agregarla para ver su detalle completo?",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val periodId = activePeriod?.id
                        pendingPensumCourse = null
                        if (periodId != null) {
                            flowScope.launch {
                                val saved = repository.saveSubject(
                                    userId = userId,
                                    input = SaveSubjectInput(
                                        periodId = periodId,
                                        name = unenrolledCourse.name,
                                        code = unenrolledCourse.code,
                                        credits = unenrolledCourse.credits.coerceAtLeast(1),
                                        classroom = "",
                                        teacherId = unenrolledCourse.teacher?.id,
                                        teacherName = unenrolledCourse.teacher?.name.orEmpty(),
                                        teacherEmail = unenrolledCourse.teacher?.email,
                                        gradingScale = GradingScale.Scale20,
                                        passingGrade = 10.0,
                                        linkToCurriculum = false,
                                        scheduleBlocks = emptyList(),
                                    ),
                                )
                                when (saved) {
                                    is AppResult.Success -> backStack.add(AcademicDestination.Detail(saved.value))
                                    is AppResult.Failure -> pdfExportFeedback = "No se pudo abrir la materia."
                                }
                            }
                        }
                    },
                ) {
                    Text("Agregar y ver detalle")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPensumCourse = null }) { Text("Cerrar") }
            },
        )
    }

    val feedback = pdfExportFeedback
    if (feedback != null) {
        AlertDialog(
            onDismissRequest = { pdfExportFeedback = null },
            title = { Text("Aviso") },
            text = { Text(feedback) },
            confirmButton = {
                TextButton(onClick = { pdfExportFeedback = null }) { Text("Cerrar") }
            },
        )
    }
}
