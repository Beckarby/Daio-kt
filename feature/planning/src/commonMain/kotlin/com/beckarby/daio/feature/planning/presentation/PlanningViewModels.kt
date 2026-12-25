package com.beckarby.daio.feature.planning.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.SystemDaioClock
import com.beckarby.daio.feature.planning.domain.model.Task
import com.beckarby.daio.feature.planning.domain.model.TaskModality
import com.beckarby.daio.feature.planning.domain.model.TaskPriority
import com.beckarby.daio.feature.planning.domain.model.TaskStatus
import com.beckarby.daio.feature.planning.domain.repository.PlanningRepository
import com.beckarby.daio.feature.planning.domain.repository.SaveTaskInput
import com.beckarby.daio.feature.planning.domain.repository.TaskAttachmentInput
import com.beckarby.daio.feature.planning.domain.repository.TaskCriterionInput
import com.beckarby.daio.feature.planning.domain.usecase.CalendarEngine
import com.beckarby.daio.feature.planning.domain.usecase.TaskStateMachine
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
class TasksViewModel(
    private val userId: String,
    private val repository: PlanningRepository,
    private val activePeriodStore: ActivePeriodStore,
    private val clock: DaioClock = SystemDaioClock(),
) : ViewModel() {

    private val filter = MutableStateFlow(TaskFilter.All)

    private val tasksFlow = activePeriodStore.activePeriod.flatMapLatest { period ->
        if (period == null) flowOf(emptyList())
        else repository.observeTasks(userId, period.id)
    }

    val uiState: StateFlow<TasksUiState> = combine(
        tasksFlow,
        filter,
    ) { tasks, currentFilter ->
        val nonDrafts = tasks.filter { !it.isDraft }
        val completedCount = nonDrafts.count { it.status.isCompleted }
        val pendingCount = nonDrafts.count { !it.status.isCompleted }
        val percent = if (nonDrafts.isEmpty()) 0 else (completedCount * 100) / nonDrafts.size

        val filtered = when (currentFilter) {
            TaskFilter.All -> tasks
            TaskFilter.Pending -> tasks.filter { !it.status.isCompleted }
            TaskFilter.Completed -> tasks.filter { it.status.isCompleted }
        }

        val todayEpochDays = clock.nowMillis().floorDiv(86_400_000L)
        TasksUiState(
            filter = currentFilter,
            pendingCount = pendingCount,
            completionPercent = percent,
            tasks = filtered.map { it.toItemUi(todayEpochDays) },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState(),
    )

    fun onFilterSelected(selected: TaskFilter) {
        filter.value = selected
    }

    fun toggleTaskCompletion(taskId: String, currentStatus: TaskStatus) {
        viewModelScope.launch {
            val target = TaskStateMachine.toggleCompletionTarget(currentStatus)
            repository.transitionStatus(userId, taskId, target)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(userId, taskId)
        }
    }
}

class TaskDetailViewModel(
    private val userId: String,
    private val taskId: String,
    private val repository: PlanningRepository,
) : ViewModel() {

    val detailState: StateFlow<TaskDetailUi?> = repository.observeTask(userId, taskId)
        .combine(MutableStateFlow(Unit)) { task, _ -> task?.toDetailUi() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    private val _gradeDialog = MutableStateFlow<GradeDialogState?>(null)
    val gradeDialog: StateFlow<GradeDialogState?> = _gradeDialog.asStateFlow()

    private val _deletedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val deletedEvents: SharedFlow<Unit> = _deletedEvents.asSharedFlow()

    fun markDelivered() {
        viewModelScope.launch {
            repository.transitionStatus(userId, taskId, TaskStatus.Delivered)
        }
    }

    fun reopenPending() {
        viewModelScope.launch {
            repository.transitionStatus(userId, taskId, TaskStatus.Pending)
        }
    }

    fun openGradeDialog() {
        _gradeDialog.value = GradeDialogState()
    }

    fun dismissGradeDialog() {
        _gradeDialog.value = null
    }

    fun onGradeTextChange(text: String) {
        _gradeDialog.update { it?.copy(gradeText = text, error = null) }
    }

    fun submitGrade() {
        val grade = _gradeDialog.value?.gradeText?.toDoubleOrNull()
        if (grade == null || grade < 0.0) {
            _gradeDialog.update { it?.copy(error = "Ingresa una calificación válida") }
            return
        }
        viewModelScope.launch {
            repository.transitionStatus(userId, taskId, TaskStatus.Graded, grade = grade)
            _gradeDialog.value = null
        }
    }

    fun deleteTask() {
        viewModelScope.launch {
            repository.deleteTask(userId, taskId)
            _deletedEvents.tryEmit(Unit)
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TaskFormViewModel(
    private val userId: String,
    private val editingTaskId: String?,
    private val repository: PlanningRepository,
    private val activePeriodStore: ActivePeriodStore,
    clock: DaioClock = SystemDaioClock(),
) : ViewModel() {

    private val _state = MutableStateFlow(
        TaskFormUiState(
            taskId = editingTaskId,
            isEditMode = editingTaskId != null,
            dueDate = CalendarEngine.todayIso(clock),
        ),
    )
    val state: StateFlow<TaskFormUiState> = _state.asStateFlow()

    private val _savedEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val savedEvents: SharedFlow<String> = _savedEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            activePeriodStore.activePeriod.flatMapLatest { period ->
                if (period == null) flowOf(emptyList())
                else repository.observeSubjectOptions(userId, period.id)
            }.collect { subjects ->
                _state.update { current ->
                    val selectedLabel = subjects.firstOrNull { it.id == current.selectedSubjectId }
                        ?.let { "${it.code} · ${it.name}" }
                        ?: "Sin materia asignada"
                    current.copy(
                        availableSubjects = subjects,
                        selectedSubjectLabel = selectedLabel,
                    )
                }
            }
        }

        if (editingTaskId != null) {
            viewModelScope.launch {
                val existing: Task? = repository.observeTask(userId, editingTaskId).first()
                if (existing != null) {
                    _state.update {
                        it.copy(
                            title = existing.title,
                            selectedSubjectId = existing.subject?.id,
                            selectedSubjectLabel = existing.subject?.let { s -> "${s.code} · ${s.name}" }
                                ?: "Sin materia asignada",
                            description = existing.description,
                            modality = existing.modality,
                            teamSize = existing.teamSize.coerceAtLeast(3),
                            dueDate = existing.dueDate,
                            dueTime = existing.dueTime,
                            weightText = existing.weightPercent.toInt().toString(),
                            priority = existing.priority,
                            criteria = existing.criteria.map { c ->
                                TaskCriterionDraft(c.id, c.description, c.weightPercent.toInt().toString())
                            },
                            attachments = existing.attachments.map { a ->
                                TaskAttachmentDraft(a.id, a.fileName, a.metaLabel)
                            },
                            remind1dBefore = existing.remind1dBefore,
                            remind2hBefore = existing.remind2hBefore,
                        )
                    }
                }
            }
        }
    }

    fun onTitleChange(value: String) {
        _state.update { it.copy(title = value, titleError = null) }
    }

    fun onSubjectSelected(subjectId: String?) {
        _state.update { current ->
            val label = current.availableSubjects.firstOrNull { it.id == subjectId }
                ?.let { "${it.code} · ${it.name}" }
                ?: "Sin materia asignada"
            current.copy(selectedSubjectId = subjectId, selectedSubjectLabel = label)
        }
    }

    fun onDescriptionChange(value: String) {
        _state.update { it.copy(description = value) }
    }

    fun onModalitySelected(modality: TaskModality) {
        _state.update { it.copy(modality = modality) }
    }

    fun onTeamSizeChange(size: Int) {
        _state.update { it.copy(teamSize = size.coerceIn(3, 20)) }
    }

    fun onDueDateChange(value: String) {
        _state.update { it.copy(dueDate = value) }
    }

    fun onDueTimeChange(value: String) {
        _state.update { it.copy(dueTime = value) }
    }

    fun onWeightTextChange(value: String) {
        _state.update { it.copy(weightText = value.filter { ch -> ch.isDigit() || ch == '.' }) }
    }

    fun onPrioritySelected(priority: TaskPriority) {
        _state.update { it.copy(priority = priority) }
    }

    fun addCriterion() {
        _state.update {
            it.copy(
                criteria = it.criteria + TaskCriterionDraft(),
                criteriaError = null,
            )
        }
    }

    fun updateCriterion(index: Int, description: String? = null, weightText: String? = null) {
        _state.update { current ->
            val updated = current.criteria.mapIndexed { idx, item ->
                if (idx != index) item
                else item.copy(
                    description = description ?: item.description,
                    weightText = weightText ?: item.weightText,
                )
            }
            current.copy(criteria = updated, criteriaError = null)
        }
    }

    fun removeCriterion(index: Int) {
        _state.update { current ->
            current.copy(
                criteria = current.criteria.filterIndexed { idx, _ -> idx != index },
                criteriaError = null,
            )
        }
    }

    fun addSampleAttachment(fileName: String, metaLabel: String) {
        _state.update {
            it.copy(attachments = it.attachments + TaskAttachmentDraft(fileName = fileName, metaLabel = metaLabel))
        }
    }

    fun removeAttachment(index: Int) {
        _state.update { current ->
            current.copy(attachments = current.attachments.filterIndexed { idx, _ -> idx != index })
        }
    }

    fun onRemind1dChange(enabled: Boolean) {
        _state.update { it.copy(remind1dBefore = enabled) }
    }

    fun onRemind2hChange(enabled: Boolean) {
        _state.update { it.copy(remind2hBefore = enabled) }
    }

    fun save(asDraft: Boolean) {
        val current = _state.value
        val periodId = activePeriodStore.activePeriod.value?.id ?: return
        if (current.isSaving) return

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            val result = repository.saveTask(
                userId = userId,
                input = SaveTaskInput(
                    taskId = current.taskId,
                    periodId = periodId,
                    subjectId = current.selectedSubjectId,
                    title = current.title,
                    description = current.description,
                    modality = current.modality,
                    teamSize = current.teamSize,
                    dueDate = current.dueDate,
                    dueTime = current.dueTime,
                    weightPercent = current.weightText.toDoubleOrNull() ?: 0.0,
                    priority = current.priority,
                    isDraft = asDraft,
                    remind1dBefore = current.remind1dBefore,
                    remind2hBefore = current.remind2hBefore,
                    criteria = current.criteria
                        .filter { it.description.isNotBlank() }
                        .map {
                            TaskCriterionInput(
                                id = it.id,
                                description = it.description,
                                weightPercent = it.weightText.toDoubleOrNull() ?: 0.0,
                            )
                        },
                    attachments = current.attachments.map {
                        TaskAttachmentInput(
                            id = it.id,
                            fileName = it.fileName,
                            metaLabel = it.metaLabel,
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
                            titleError = validation?.fieldErrors?.get("title"),
                            criteriaError = validation?.fieldErrors?.get("criteria"),
                        )
                    }
                }
            }
        }
    }
}
