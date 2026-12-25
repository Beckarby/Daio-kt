package com.beckarby.daio.feature.academic.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.platform.currentLocalDateTime
import com.beckarby.daio.feature.academic.domain.model.GradingScale
import com.beckarby.daio.feature.academic.domain.model.ScheduleBlockType
import com.beckarby.daio.feature.academic.domain.model.Subject
import com.beckarby.daio.feature.academic.domain.model.Teacher
import com.beckarby.daio.feature.academic.domain.repository.AcademicRepository
import com.beckarby.daio.feature.academic.domain.repository.SaveEvaluationInput
import com.beckarby.daio.feature.academic.domain.repository.SaveSubjectInput
import com.beckarby.daio.feature.academic.domain.repository.ScheduleBlockInput
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SubjectsViewModel(
    private val userId: String,
    private val repository: AcademicRepository,
    private val activePeriodStore: ActivePeriodStore,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedTabIndex = MutableStateFlow(0)

    private val subjectsFlow = activePeriodStore.activePeriod.flatMapLatest { period ->
        if (period == null) flowOf(emptyList())
        else repository.observeSubjects(userId, period.id)
    }

    val uiState: StateFlow<SubjectsUiState> = combine(
        subjectsFlow,
        searchQuery,
        selectedTabIndex,
    ) { subjects, query, tabIndex ->
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) {
            subjects
        } else {
            subjects.filter {
                it.name.lowercase().contains(q) ||
                    it.code.lowercase().contains(q) ||
                    (it.teacher?.name?.lowercase()?.contains(q) == true)
            }
        }
        SubjectsUiState(
            searchQuery = query,
            selectedTabIndex = tabIndex,
            subjects = filtered.map { it.toListItemUi() },
            totalCredits = subjects.sumOf { it.credits },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SubjectsUiState(),
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onTabSelected(index: Int) {
        selectedTabIndex.value = index
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch {
            repository.deleteSubject(userId, subjectId)
        }
    }
}

class SubjectDetailViewModel(
    private val userId: String,
    private val subjectId: String,
    private val repository: AcademicRepository,
    private val activePeriodStore: ActivePeriodStore,
) : ViewModel() {

    val detailState: StateFlow<SubjectDetailUi?> = combine(
        repository.observeSubject(userId, subjectId),
        activePeriodStore.activePeriod,
    ) { subject, period ->
        subject?.toDetailUi(period?.name ?: "")
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    private val _evaluationDialog = MutableStateFlow<EvaluationDialogState?>(null)
    val evaluationDialog: StateFlow<EvaluationDialogState?> = _evaluationDialog.asStateFlow()

    fun openAddEvaluationDialog() {
        val now = currentLocalDateTime()
        val todayIso = "${now.year.toString().padStart(4, '0')}-${now.month.toString().padStart(2, '0')}-${now.day.toString().padStart(2, '0')}"
        _evaluationDialog.value = EvaluationDialogState(dateLabel = todayIso)
    }

    fun openEditEvaluationDialog(item: EvaluationItemUi) {
        val now = currentLocalDateTime()
        val todayIso = "${now.year.toString().padStart(4, '0')}-${now.month.toString().padStart(2, '0')}-${now.day.toString().padStart(2, '0')}"
        val existingDate = item.dateLabel?.trim().orEmpty()
        _evaluationDialog.value = EvaluationDialogState(
            evaluationId = item.id,
            name = item.name,
            weightText = item.weightPercent.toInt().toString(),
            gradeText = item.grade?.toString() ?: "",
            dateLabel = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(existingDate)) existingDate else todayIso,
        )
    }

    fun dismissEvaluationDialog() {
        _evaluationDialog.value = null
    }

    fun updateEvaluationDialog(transform: (EvaluationDialogState) -> EvaluationDialogState) {
        _evaluationDialog.update { current -> current?.let(transform)?.copy(error = null) }
    }

    fun submitEvaluationDialog() {
        val dialog = _evaluationDialog.value ?: return
        val weight = dialog.weightText.toDoubleOrNull()
        val grade = dialog.gradeText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        val trimmedDate = dialog.dateLabel.trim()

        if (weight == null || weight <= 0.0) {
            _evaluationDialog.update { it?.copy(error = "Ingresa una ponderación válida (%)") }
            return
        }
        if (dialog.gradeText.isNotBlank() && grade == null) {
            _evaluationDialog.update { it?.copy(error = "Nota inválida") }
            return
        }
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmedDate)) {
            _evaluationDialog.update { it?.copy(error = "Selecciona una fecha válida para mostrarla en el calendario") }
            return
        }

        viewModelScope.launch {
            val result = repository.saveEvaluation(
                userId = userId,
                input = SaveEvaluationInput(
                    evaluationId = dialog.evaluationId,
                    subjectId = subjectId,
                    name = dialog.name,
                    weightPercent = weight,
                    grade = grade,
                    dateLabel = trimmedDate,
                ),
            )
            when (result) {
                is AppResult.Success -> _evaluationDialog.value = null
                is AppResult.Failure -> {
                    val validation = result.error as? AppError.Validation
                    val msg = validation?.fieldErrors?.values?.firstOrNull() ?: "No se pudo guardar"
                    _evaluationDialog.update { it?.copy(error = msg) }
                }
            }
        }
    }

    fun deleteEvaluation(evaluationId: String) {
        viewModelScope.launch {
            repository.deleteEvaluation(userId, evaluationId)
        }
    }
}

class SubjectFormViewModel(
    private val userId: String,
    private val editingSubjectId: String?,
    private val repository: AcademicRepository,
    private val activePeriodStore: ActivePeriodStore,
) : ViewModel() {

    private val _state = MutableStateFlow(
        SubjectFormUiState(
            subjectId = editingSubjectId,
            isEditMode = editingSubjectId != null,
        ),
    )
    val state: StateFlow<SubjectFormUiState> = _state.asStateFlow()

    private val _savedEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val savedEvents: SharedFlow<String> = _savedEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.observeTeachers(userId).collect { teachers ->
                _state.update { it.copy(availableTeachers = teachers) }
            }
        }
        if (editingSubjectId != null) {
            viewModelScope.launch {
                val existing: Subject? = repository.observeSubject(userId, editingSubjectId).first()
                if (existing != null) {
                    _state.update {
                        it.copy(
                            name = existing.name,
                            code = existing.code,
                            credits = existing.credits,
                            classroom = existing.classroom,
                            selectedTeacherId = existing.teacher?.id,
                            teacherQuery = existing.teacher?.name ?: "",
                            teacherEmail = existing.teacher?.email ?: "",
                            scheduleBlocks = if (existing.scheduleBlocks.isEmpty()) {
                                listOf(ScheduleBlockDraft())
                            } else {
                                existing.scheduleBlocks.map { block ->
                                    ScheduleBlockDraft(
                                        id = block.id,
                                        selectedDays = block.days.toSet(),
                                        startTime = block.startTime,
                                        endTime = block.endTime,
                                        type = block.type,
                                        classroom = block.classroom,
                                    )
                                }
                            },
                            gradingScale = existing.gradingScale,
                            passingGradeText = existing.passingGrade.toString(),
                            linkToCurriculum = existing.linkToCurriculum,
                        )
                    }
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _state.update { it.copy(name = value.take(60), nameError = null) }
    }

    fun onCodeChange(value: String) {
        _state.update { it.copy(code = value.uppercase(), codeError = null) }
    }

    fun onCreditsChange(value: Int) {
        _state.update { it.copy(credits = value.coerceIn(1, 20)) }
    }

    fun onClassroomChange(value: String) {
        _state.update { it.copy(classroom = value) }
    }

    fun onTeacherQueryChange(query: String) {
        _state.update {
            it.copy(
                teacherQuery = query,
                selectedTeacherId = null,
            )
        }
    }

    fun onTeacherSelected(teacher: Teacher) {
        _state.update {
            it.copy(
                selectedTeacherId = teacher.id,
                teacherQuery = teacher.name,
                teacherEmail = teacher.email ?: "",
            )
        }
    }

    fun onCreateNewTeacherFromQuery() {
        _state.update { it.copy(selectedTeacherId = null) }
    }

    fun onTeacherEmailChange(value: String) {
        _state.update { it.copy(teacherEmail = value) }
    }

    fun onToggleDay(blockIndex: Int, day: String) {
        _state.update { current ->
            val updated = current.scheduleBlocks.mapIndexed { idx, block ->
                if (idx != blockIndex) block
                else {
                    val nextDays = if (day in block.selectedDays) {
                        block.selectedDays - day
                    } else {
                        block.selectedDays + day
                    }
                    block.copy(selectedDays = nextDays)
                }
            }
            current.copy(scheduleBlocks = updated, scheduleError = null)
        }
    }

    fun onBlockStartTimeChange(blockIndex: Int, value: String) {
        updateBlock(blockIndex) { it.copy(startTime = value) }
    }

    fun onBlockEndTimeChange(blockIndex: Int, value: String) {
        updateBlock(blockIndex) { it.copy(endTime = value) }
    }

    fun onBlockTypeChange(blockIndex: Int, type: ScheduleBlockType) {
        updateBlock(blockIndex) { it.copy(type = type) }
    }

    fun onBlockClassroomChange(blockIndex: Int, value: String) {
        updateBlock(blockIndex) { it.copy(classroom = value) }
    }

    fun addScheduleBlock() {
        _state.update {
            it.copy(
                scheduleBlocks = it.scheduleBlocks + ScheduleBlockDraft(
                    selectedDays = setOf("VIE"),
                    startTime = "10:00",
                    endTime = "12:00",
                    type = ScheduleBlockType.Practice,
                ),
            )
        }
    }

    fun removeScheduleBlock(index: Int) {
        _state.update { current ->
            if (current.scheduleBlocks.size <= 1) current
            else current.copy(scheduleBlocks = current.scheduleBlocks.filterIndexed { i, _ -> i != index })
        }
    }

    fun onGradingScaleSelected(scale: GradingScale) {
        _state.update {
            it.copy(
                gradingScale = scale,
                passingGradeText = scale.defaultPassingGrade.toString(),
            )
        }
    }

    fun onPassingGradeChange(value: String) {
        _state.update { it.copy(passingGradeText = value) }
    }

    fun onLinkToCurriculumChange(linked: Boolean) {
        _state.update { it.copy(linkToCurriculum = linked) }
    }

    fun save() {
        val current = _state.value
        val periodId = activePeriodStore.activePeriod.value?.id ?: return
        if (current.isSaving) return

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            val result = repository.saveSubject(
                userId = userId,
                input = SaveSubjectInput(
                    subjectId = current.subjectId,
                    periodId = periodId,
                    name = current.name,
                    code = current.code,
                    credits = current.credits,
                    classroom = current.classroom,
                    teacherId = current.selectedTeacherId,
                    teacherName = current.teacherQuery,
                    teacherEmail = current.teacherEmail,
                    gradingScale = current.gradingScale,
                    passingGrade = current.passingGradeText.toDoubleOrNull()
                        ?: current.gradingScale.defaultPassingGrade,
                    linkToCurriculum = current.linkToCurriculum,
                    scheduleBlocks = current.scheduleBlocks.map { block ->
                        ScheduleBlockInput(
                            id = block.id,
                            days = block.selectedDays.toList(),
                            startTime = block.startTime,
                            endTime = block.endTime,
                            type = block.type,
                            classroom = block.classroom,
                        )
                    },
                ),
            )
            when (result) {
                is AppResult.Success -> {
                    _state.update { it.copy(isSaving = false) }
                    _savedEvents.tryEmit(result.value)
                }
                is AppResult.Failure -> {
                    val validation = result.error as? AppError.Validation
                    _state.update {
                        it.copy(
                            isSaving = false,
                            nameError = validation?.fieldErrors?.get("name"),
                            codeError = validation?.fieldErrors?.get("code"),
                            scheduleError = validation?.fieldErrors?.get("schedule"),
                        )
                    }
                }
            }
        }
    }

    private fun updateBlock(index: Int, transform: (ScheduleBlockDraft) -> ScheduleBlockDraft) {
        _state.update { current ->
            current.copy(
                scheduleBlocks = current.scheduleBlocks.mapIndexed { idx, block ->
                    if (idx == index) transform(block) else block
                },
            )
        }
    }
}
