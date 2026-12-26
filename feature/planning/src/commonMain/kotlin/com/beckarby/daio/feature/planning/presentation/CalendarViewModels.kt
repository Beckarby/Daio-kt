package com.beckarby.daio.feature.planning.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.SystemDaioClock
import com.beckarby.daio.core.platform.ReminderScheduler
import com.beckarby.daio.feature.planning.domain.model.AttendanceModality
import com.beckarby.daio.feature.planning.domain.model.CalendarEvent
import com.beckarby.daio.feature.planning.domain.model.EvaluationOption
import com.beckarby.daio.feature.planning.domain.model.EventType
import com.beckarby.daio.feature.planning.domain.model.SubjectOption
import com.beckarby.daio.feature.planning.domain.repository.CalendarRepository
import com.beckarby.daio.feature.planning.domain.repository.PlanningRepository
import com.beckarby.daio.feature.planning.domain.repository.SaveEventInput
import com.beckarby.daio.feature.planning.domain.usecase.CalendarEngine
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val userId: String,
    private val calendarRepository: CalendarRepository,
    private val planningRepository: PlanningRepository,
    private val activePeriodStore: ActivePeriodStore,
    clock: DaioClock,
    initialViewMode: CalendarViewMode = CalendarViewMode.Month,
) : ViewModel() {

    private val todayEpochDay = CalendarEngine.todayEpochDays(clock)
    private val initialTriple = CalendarEngine.fromEpochDays(todayEpochDay)
    private val currentYearMonth = MutableStateFlow(initialTriple.first to initialTriple.second)
    private val selectedDate = MutableStateFlow(
        CalendarEngine.formatIso(initialTriple.first, initialTriple.second, initialTriple.third),
    )
    private val viewMode = MutableStateFlow(initialViewMode)

    private val dataFlow = activePeriodStore.activePeriod.flatMapLatest { period ->
        if (period == null) {
            flowOf(CalendarBundle())
        } else {
            combine(
                calendarRepository.observeEvents(userId, period.id),
                planningRepository.observeTasks(userId, period.id),
                calendarRepository.observeScheduleSlots(userId, period.id),
                calendarRepository.observeEvaluationOptions(userId, period.id),
                planningRepository.observeSubjectOptions(userId, period.id),
            ) { events, tasks, slots, evaluations, subjects ->
                CalendarBundle(events, tasks, slots, evaluations, subjects)
            }
        }
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        dataFlow,
        currentYearMonth,
        selectedDate,
        viewMode,
    ) { bundle, (year, month), selectedIso, mode ->
        val period = activePeriodStore.activePeriod.value
        val currentWeek = (period?.currentWeek ?: 1).coerceAtLeast(1)
        val totalWeeks = (period?.totalWeeks ?: 16).coerceAtLeast(1)
        val weekStartMonday = todayEpochDay - (CalendarEngine.dayOfWeek(todayEpochDay) - 1)
        val periodStartEpochDay = weekStartMonday - ((currentWeek - 1).toLong() * 7L)
        val periodEndEpochDay = periodStartEpochDay + (totalWeeks.toLong() * 7L) - 1L

        val monthCells = CalendarEngine.buildMonthGrid(
            year = year,
            month = month,
            events = bundle.events,
            tasks = bundle.tasks,
            scheduleSlots = bundle.slots,
            evaluations = bundle.evaluations,
            periodStartEpochDay = periodStartEpochDay,
            periodEndEpochDay = periodEndEpochDay,
        )
        val weekLabels = listOf("LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB", "DOM")
        val weekCells = CalendarEngine.buildWeekDates(selectedIso).mapIndexed { index, (iso, day) ->
            WeekDayCellUi(isoDate = iso, dayShortLabel = weekLabels[index], dayNumber = day)
        }
        val agenda = CalendarEngine.buildAgendaForDate(
            isoDate = selectedIso,
            events = bundle.events,
            tasks = bundle.tasks,
            scheduleSlots = bundle.slots,
            evaluations = bundle.evaluations,
            subjects = bundle.subjects,
            periodStartEpochDay = periodStartEpochDay,
            periodEndEpochDay = periodEndEpochDay,
        ).map { it.toCardUi() }

        CalendarUiState(
            viewMode = mode,
            monthTitle = CalendarEngine.formatMonthTitle(year, month),
            selectedDateIso = selectedIso,
            selectedDateTitle = "Actividades del ${CalendarEngine.formatReadableDate(selectedIso)}",
            monthCells = monthCells,
            weekCells = weekCells,
            agendaItems = agenda,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState(),
    )

    fun onViewModeSelected(mode: CalendarViewMode) {
        viewMode.value = mode
    }

    fun onDateSelected(isoDate: String) {
        selectedDate.value = isoDate
    }

    fun previousMonth() {
        if (viewMode.value == CalendarViewMode.Week) {
            shiftSelectedWeek(-7L)
        } else {
            currentYearMonth.update { (y, m) -> if (m == 1) (y - 1) to 12 else y to (m - 1) }
        }
    }

    fun nextMonth() {
        if (viewMode.value == CalendarViewMode.Week) {
            shiftSelectedWeek(7L)
        } else {
            currentYearMonth.update { (y, m) -> if (m == 12) (y + 1) to 1 else y to (m + 1) }
        }
    }

    private fun shiftSelectedWeek(deltaDays: Long) {
        val currentEpoch = CalendarEngine.parseIsoToEpochDays(selectedDate.value) ?: todayEpochDay
        val nextEpoch = currentEpoch + deltaDays
        val (y, m, d) = CalendarEngine.fromEpochDays(nextEpoch)
        selectedDate.value = CalendarEngine.formatIso(y, m, d)
        currentYearMonth.value = y to m
    }

    private data class CalendarBundle(
        val events: List<CalendarEvent> = emptyList(),
        val tasks: List<com.beckarby.daio.feature.planning.domain.model.Task> = emptyList(),
        val slots: List<com.beckarby.daio.feature.planning.domain.model.ScheduleSlot> = emptyList(),
        val evaluations: List<com.beckarby.daio.feature.planning.domain.model.EvaluationOption> = emptyList(),
        val subjects: List<com.beckarby.daio.feature.planning.domain.model.SubjectOption> = emptyList(),
    )
}

class EventDetailViewModel(
    private val userId: String,
    private val eventId: String,
    private val repository: CalendarRepository,
) : ViewModel() {

    val detailState: StateFlow<EventDetailUi?> = repository.observeEvent(userId, eventId)
        .map { it?.toDetailUi() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    private val _deletedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val deletedEvents: SharedFlow<Unit> = _deletedEvents.asSharedFlow()

    fun toggleTopic(topicId: String, currentlyReviewed: Boolean) {
        viewModelScope.launch {
            repository.toggleTopicReviewed(userId, topicId, !currentlyReviewed)
        }
    }

    fun toggleReminder(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateReminder(userId, eventId, if (enabled) 60 else 0)
        }
    }

    fun deleteEvent() {
        viewModelScope.launch {
            repository.deleteEvent(userId, eventId)
            _deletedEvents.tryEmit(Unit)
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class EventFormViewModel(
    private val userId: String,
    private val editingEventId: String?,
    private val initialDateIso: String,
    private val calendarRepository: CalendarRepository,
    private val planningRepository: PlanningRepository,
    private val activePeriodStore: ActivePeriodStore,
    clock: DaioClock = SystemDaioClock(),
) : ViewModel() {

    private val _state = MutableStateFlow(
        EventFormUiState(
            eventId = editingEventId,
            isEditMode = editingEventId != null,
            eventDate = initialDateIso.ifBlank { CalendarEngine.todayIso(clock) },
        ),
    )
    val state: StateFlow<EventFormUiState> = _state.asStateFlow()

    private val _savedEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val savedEvents: SharedFlow<String> = _savedEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            activePeriodStore.activePeriod.flatMapLatest { period ->
                if (period == null) flowOf(emptyList<SubjectOption>() to emptyList<EvaluationOption>())
                else combine(
                    planningRepository.observeSubjectOptions(userId, period.id),
                    calendarRepository.observeEvaluationOptions(userId, period.id),
                ) { subjects, evals -> subjects to evals }
            }.collect { (subjects, evals) ->
                _state.update { current ->
                    val subjLabel = subjects.firstOrNull { it.id == current.selectedSubjectId }
                        ?.let { "${it.code} · ${it.name}" }
                        ?: "Sin materia asociada"
                    val evalLabel = evals.firstOrNull { it.id == current.selectedEvaluationId }
                        ?.let { "${it.name} (${it.weightPercent.toInt()}%)" }
                        ?: "Sin evaluación vinculada"
                    current.copy(
                        availableSubjects = subjects,
                        selectedSubjectLabel = subjLabel,
                        availableEvaluations = evals,
                        selectedEvaluationLabel = evalLabel,
                    )
                }
            }
        }

        if (editingEventId != null) {
            viewModelScope.launch {
                val existing = calendarRepository.observeEvent(userId, editingEventId).first()
                if (existing != null) {
                    _state.update {
                        it.copy(
                            eventType = existing.eventType,
                            title = existing.title,
                            selectedSubjectId = existing.subject?.id,
                            selectedSubjectLabel = existing.subject?.let { s -> "${s.code} · ${s.name}" }
                                ?: "Sin materia asociada",
                            selectedEvaluationId = existing.evaluation?.id,
                            selectedEvaluationLabel = existing.evaluation?.let { e ->
                                "${e.name} (${e.weightPercent.toInt()}%)"
                            } ?: "Sin evaluación vinculada",
                            description = existing.description,
                            eventDate = existing.eventDate,
                            startTime = existing.startTime,
                            endTime = existing.endTime,
                            isAllDay = existing.isAllDay,
                            repeatWeekly = existing.repeatWeekly,
                            attendanceModality = existing.attendanceModality,
                            location = existing.location,
                            syncGoogleCalendar = existing.syncGoogleCalendar,
                            reminderMinutes = existing.reminderMinutes,
                            topics = existing.topics.map { t -> t.title },
                            requirements = existing.requirements.map { r -> r.title },
                        )
                    }
                }
            }
        }
    }

    fun onEventTypeSelected(type: EventType) {
        _state.update { it.copy(eventType = type) }
    }

    fun onTitleChange(value: String) {
        _state.update { it.copy(title = value, titleError = null) }
    }

    fun onSubjectSelected(subjectId: String?) {
        _state.update { current ->
            val label = current.availableSubjects.firstOrNull { it.id == subjectId }
                ?.let { "${it.code} · ${it.name}" }
                ?: "Sin materia asociada"
            current.copy(
                selectedSubjectId = subjectId,
                selectedSubjectLabel = label,
                selectedEvaluationId = null,
                selectedEvaluationLabel = "Sin evaluación vinculada",
            )
        }
    }

    fun onEvaluationSelected(evaluationId: String?) {
        _state.update { current ->
            val eval = current.availableEvaluations.firstOrNull { it.id == evaluationId }
            current.copy(
                selectedEvaluationId = evaluationId,
                selectedEvaluationLabel = eval?.let { "${it.name} (${it.weightPercent.toInt()}%)" }
                    ?: "Sin evaluación vinculada",
            )
        }
    }

    fun onDescriptionChange(value: String) {
        _state.update { it.copy(description = value) }
    }

    fun onDateChange(value: String) {
        _state.update { it.copy(eventDate = value) }
    }

    fun onStartTimeChange(value: String) {
        _state.update { it.copy(startTime = value) }
    }

    fun onEndTimeChange(value: String) {
        _state.update { it.copy(endTime = value) }
    }

    fun onAllDayChange(allDay: Boolean) {
        _state.update { it.copy(isAllDay = allDay) }
    }

    fun onRepeatWeeklyChange(repeat: Boolean) {
        _state.update { it.copy(repeatWeekly = repeat) }
    }

    fun onModalitySelected(modality: AttendanceModality) {
        _state.update { it.copy(attendanceModality = modality) }
    }

    fun onLocationChange(value: String) {
        _state.update { it.copy(location = value) }
    }

    fun onSyncGoogleCalendarChange(sync: Boolean) {
        _state.update { it.copy(syncGoogleCalendar = sync) }
    }

    fun onReminderMinutesSelected(minutes: Int) {
        _state.update { it.copy(reminderMinutes = minutes) }
    }

    fun onNewTopicDraftChange(value: String) {
        _state.update { it.copy(newTopicDraft = value) }
    }

    fun addTopic() {
        _state.update { current ->
            val trimmed = current.newTopicDraft.trim()
            if (trimmed.isBlank()) current
            else current.copy(topics = current.topics + trimmed, newTopicDraft = "")
        }
    }

    fun removeTopic(index: Int) {
        _state.update { it.copy(topics = it.topics.filterIndexed { idx, _ -> idx != index }) }
    }

    fun onNewRequirementDraftChange(value: String) {
        _state.update { it.copy(newRequirementDraft = value) }
    }

    fun addRequirement() {
        _state.update { current ->
            val trimmed = current.newRequirementDraft.trim()
            if (trimmed.isBlank()) current
            else current.copy(requirements = current.requirements + trimmed, newRequirementDraft = "")
        }
    }

    fun removeRequirement(index: Int) {
        _state.update { it.copy(requirements = it.requirements.filterIndexed { idx, _ -> idx != index }) }
    }

    fun save() {
        val current = _state.value
        val periodId = activePeriodStore.activePeriod.value?.id ?: return
        if (current.isSaving) return

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            val result = calendarRepository.saveEvent(
                userId = userId,
                input = SaveEventInput(
                    eventId = current.eventId,
                    periodId = periodId,
                    subjectId = current.selectedSubjectId,
                    evaluationId = current.selectedEvaluationId,
                    eventType = current.eventType,
                    title = current.title,
                    description = current.description,
                    eventDate = current.eventDate,
                    startTime = current.startTime,
                    endTime = current.endTime,
                    isAllDay = current.isAllDay,
                    repeatWeekly = current.repeatWeekly,
                    attendanceModality = current.attendanceModality,
                    location = current.location,
                    syncGoogleCalendar = current.syncGoogleCalendar,
                    reminderMinutes = current.reminderMinutes,
                    topics = current.topics,
                    requirements = current.requirements,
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
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleViewModel(
    private val userId: String,
    private val calendarRepository: CalendarRepository,
    private val activePeriodStore: ActivePeriodStore,
) : ViewModel() {

    private val orderedDays = listOf("LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB", "DOM")

    val scheduleGroups: StateFlow<List<ScheduleDayGroupUi>> =
        activePeriodStore.activePeriod.flatMapLatest { period ->
            if (period == null) flowOf(emptyList())
            else calendarRepository.observeScheduleSlots(userId, period.id)
        }.map { slots ->
            orderedDays.map { day ->
                val daySlots = slots
                    .filter { slot ->
                        slot.days.any {
                            CalendarEngine.normalizeDayToken(it) == CalendarEngine.normalizeDayToken(day)
                        }
                    }
                    .sortedWith(
                        compareBy<com.beckarby.daio.feature.planning.domain.model.ScheduleSlot> {
                            ReminderScheduler.parseTimeToMinutes(it.startTime) ?: Int.MAX_VALUE
                        }.thenBy { it.startTime },
                    )
                ScheduleDayGroupUi(dayLabel = day, slots = daySlots)
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )
}
