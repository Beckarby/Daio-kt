package com.beckarby.daio.feature.academic.presentation

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.feature.academic.domain.model.CurriculumCourse
import com.beckarby.daio.feature.academic.domain.model.CurriculumCourseStatus
import com.beckarby.daio.feature.academic.domain.model.CurriculumOverview
import com.beckarby.daio.feature.academic.domain.model.CurriculumSemester
import com.beckarby.daio.feature.academic.domain.model.CurriculumSummary
import com.beckarby.daio.feature.academic.domain.repository.PensumRepository
import com.beckarby.daio.feature.academic.domain.repository.SavePensumCourseInput
import com.beckarby.daio.feature.academic.domain.usecase.PensumCalculator
import com.beckarby.daio.feature.academic.domain.usecase.PensumProgress
import com.beckarby.daio.feature.academic.domain.usecase.PensumSnapshot
import com.beckarby.daio.feature.academic.domain.usecase.PensumSnapshotSerializer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PensumFilter(val label: String) {
    All("Todas"),
    Approved("Aprobadas"),
    InProgress("En Curso"),
    Pending("Pendientes"),
}

@Immutable
data class PensumUiState(
    val curricula: List<CurriculumSummary> = emptyList(),
    val overview: CurriculumOverview? = null,
    val progress: PensumProgress = PensumProgress(0, 0, 0, 0.0, 0, 0, 0),
    val filter: PensumFilter = PensumFilter.All,
    val filteredSemesters: List<CurriculumSemester> = emptyList(),
    val collapsedSemesterIds: Set<String> = emptySet(),
    val approvedHistoryCourses: List<CurriculumCourse> = emptyList(),
)

@Immutable
data class SharePensumDialogState(
    val includeTeacherEmails: Boolean = false,
    val shareCode: String = "",
    val encodedJson: String = "",
)

@Immutable
data class ImportPensumDialogState(
    val rawJson: String = "",
    val previewSnapshot: PensumSnapshot? = null,
    val error: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class PensumViewModel(
    private val userId: String,
    private val repository: PensumRepository,
    private val activePeriodStore: ActivePeriodStore,
) : ViewModel() {

    private val selectedCurriculumId = MutableStateFlow<String?>(null)
    private val filter = MutableStateFlow(PensumFilter.All)
    private val collapsedIds = MutableStateFlow<Set<String>>(emptySet())

    val uiState: StateFlow<PensumUiState> = combine(
        repository.observeCurricula(userId),
        selectedCurriculumId.flatMapLatest { id -> repository.observeCurriculum(userId, id) },
        filter,
        collapsedIds,
    ) { curricula, overview, currentFilter, collapsed ->
        if (overview == null) {
            PensumUiState(curricula = curricula)
        } else {
            val progress = PensumCalculator.summarizeProgress(overview)
            val filteredSemesters = overview.semesters.map { sem ->
                val filteredCourses = when (currentFilter) {
                    PensumFilter.All -> sem.courses
                    PensumFilter.Approved -> sem.courses.filter { it.status == CurriculumCourseStatus.Approved }
                    PensumFilter.InProgress -> sem.courses.filter { it.status == CurriculumCourseStatus.InProgress }
                    PensumFilter.Pending -> sem.courses.filter { it.status == CurriculumCourseStatus.Pending }
                }
                sem.copy(courses = filteredCourses)
            }
            val approved = overview.semesters
                .flatMap { it.courses }
                .filter { it.status == CurriculumCourseStatus.Approved }

            PensumUiState(
                curricula = curricula,
                overview = overview,
                progress = progress,
                filter = currentFilter,
                filteredSemesters = filteredSemesters,
                collapsedSemesterIds = collapsed,
                approvedHistoryCourses = approved,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PensumUiState(),
    )

    private val _shareDialog = MutableStateFlow<SharePensumDialogState?>(null)
    val shareDialog: StateFlow<SharePensumDialogState?> = _shareDialog.asStateFlow()

    private val _importDialog = MutableStateFlow<ImportPensumDialogState?>(null)
    val importDialog: StateFlow<ImportPensumDialogState?> = _importDialog.asStateFlow()

    fun onFilterSelected(selected: PensumFilter) {
        filter.value = selected
    }

    fun selectCurriculum(curriculumId: String) {
        selectedCurriculumId.value = curriculumId
    }

    fun createCurriculum(programName: String, curriculumName: String, institutionName: String = "") {
        viewModelScope.launch {
            val res = repository.createCurriculum(userId, programName, curriculumName, institutionName)
            if (res is AppResult.Success) {
                selectedCurriculumId.value = res.value
            }
        }
    }

    fun toggleSemesterCollapsed(semesterId: String) {
        collapsedIds.update { current ->
            if (semesterId in current) current - semesterId else current + semesterId
        }
    }

    fun addSemester(name: String, semesterNumber: Int, isProjected: Boolean) {
        val currId = uiState.value.overview?.curriculumId ?: return
        viewModelScope.launch {
            repository.addSemester(userId, currId, name, semesterNumber, isProjected)
        }
    }

    fun moveProjectedSemester(semesterId: String, moveUp: Boolean) {
        val currId = uiState.value.overview?.curriculumId ?: return
        viewModelScope.launch {
            repository.moveProjectedSemester(userId, currId, semesterId, moveUp)
        }
    }

    fun saveCourse(
        semesterId: String,
        code: String,
        name: String,
        credits: Int,
        isElective: Boolean,
        status: CurriculumCourseStatus,
        finalGrade: Double?,
        prerequisiteCodes: List<String>,
    ) {
        val currId = uiState.value.overview?.curriculumId ?: return
        viewModelScope.launch {
            repository.saveCourse(
                userId = userId,
                input = SavePensumCourseInput(
                    curriculumId = currId,
                    semesterId = semesterId,
                    code = code,
                    name = name,
                    credits = credits,
                    isElective = isElective,
                    status = status,
                    finalGrade = finalGrade,
                    teacherId = null,
                    prerequisiteCodes = prerequisiteCodes,
                    activePeriodId = activePeriodStore.activePeriod.value?.id,
                ),
            )
        }
    }

    fun updateCourseStatus(courseId: String, status: CurriculumCourseStatus, finalGrade: Double?) {
        viewModelScope.launch {
            repository.updateCourseStatus(
                userId = userId,
                courseId = courseId,
                status = status,
                finalGrade = finalGrade,
                activePeriodId = activePeriodStore.activePeriod.value?.id,
            )
        }
    }

    fun deleteCourse(courseId: String) {
        viewModelScope.launch {
            repository.deleteCourse(userId, courseId)
        }
    }

    fun openShareDialog() {
        refreshShareSnapshot(includeEmails = false)
    }

    fun toggleShareTeacherEmails(includeEmails: Boolean) {
        refreshShareSnapshot(includeEmails = includeEmails)
    }

    fun dismissShareDialog() {
        _shareDialog.value = null
    }

    private fun refreshShareSnapshot(includeEmails: Boolean) {
        viewModelScope.launch {
            when (val res = repository.exportSnapshot(userId, includeEmails)) {
                is AppResult.Success -> {
                    _shareDialog.value = SharePensumDialogState(
                        includeTeacherEmails = includeEmails,
                        shareCode = res.value.shareCode,
                        encodedJson = PensumSnapshotSerializer.encode(res.value),
                    )
                }
                is AppResult.Failure -> Unit
            }
        }
    }

    fun openImportDialog() {
        _importDialog.value = ImportPensumDialogState()
    }

    fun dismissImportDialog() {
        _importDialog.value = null
    }

    fun onImportJsonChange(raw: String) {
        val decoded = if (raw.isBlank()) null else PensumSnapshotSerializer.decode(raw).getOrNull()
        _importDialog.value = ImportPensumDialogState(
            rawJson = raw,
            previewSnapshot = decoded,
            error = if (raw.isNotBlank() && decoded == null) "JSON de pensum inválido" else null,
        )
    }

    fun confirmImport() {
        val snapshot = _importDialog.value?.previewSnapshot ?: return
        viewModelScope.launch {
            repository.importSnapshot(userId, snapshot)
            _importDialog.value = null
        }
    }
}
