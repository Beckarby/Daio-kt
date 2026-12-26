package com.beckarby.daio.feature.planning.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.designsystem.theme.daioSlideSpec
import com.beckarby.daio.feature.planning.domain.repository.CalendarRepository
import com.beckarby.daio.feature.planning.domain.repository.PlanningRepository
import com.beckarby.daio.feature.planning.presentation.CalendarViewMode
import com.beckarby.daio.feature.planning.presentation.CalendarViewModel
import com.beckarby.daio.feature.planning.presentation.EventDetailViewModel
import com.beckarby.daio.feature.planning.presentation.EventFormViewModel
import com.beckarby.daio.feature.planning.presentation.ScheduleViewModel
import com.beckarby.daio.feature.planning.ui.screens.CalendarScreen
import com.beckarby.daio.feature.planning.ui.screens.EventDetailScreen
import com.beckarby.daio.feature.planning.ui.screens.EventFormScreen
import com.beckarby.daio.feature.planning.ui.screens.ScheduleScreen

sealed interface CalendarDestination {
    data object Calendar : CalendarDestination
    data object Schedule : CalendarDestination
    data class Detail(val eventId: String) : CalendarDestination
    data class Form(val eventId: String? = null, val initialDateIso: String = "", val nonce: Int = 0) : CalendarDestination
}

@Composable
fun CalendarFlow(
    userId: String,
    calendarRepository: CalendarRepository,
    planningRepository: PlanningRepository,
    activePeriodStore: ActivePeriodStore,
    clock: DaioClock,
    googleConnected: Boolean = false,
    initialWeekView: Boolean = false,
    onOpenTaskDetail: (String) -> Unit = {},
    onOpenSubjectDetail: (String) -> Unit = {},
    onSubScreenChanged: (Boolean) -> Unit = {},
) {
    val backStack = remember(userId) { mutableStateListOf<CalendarDestination>(CalendarDestination.Calendar) }
    var formNonce by remember(userId) { mutableStateOf(0) }
    val current = backStack.lastOrNull() ?: CalendarDestination.Calendar

    LaunchedEffect(current) {
        onSubScreenChanged(current != CalendarDestination.Calendar)
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    AnimatedContent(
        targetState = current,
        transitionSpec = {
            daioSlideSpec(isForward = targetState !is CalendarDestination.Calendar)
        },
        label = "CalendarFlowTransition",
    ) { dest ->
    when (dest) {
        CalendarDestination.Calendar -> {
            val initialMode = if (initialWeekView) CalendarViewMode.Week else CalendarViewMode.Month
            val viewModel: CalendarViewModel = viewModel(key = "calendar-$userId-$initialMode") {
                CalendarViewModel(
                    userId = userId,
                    calendarRepository = calendarRepository,
                    planningRepository = planningRepository,
                    activePeriodStore = activePeriodStore,
                    clock = clock,
                    initialViewMode = initialMode,
                )
            }
            val state by viewModel.uiState.collectAsState()
            CalendarScreen(
                state = state,
                googleConnected = googleConnected,
                onPreviousMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
                onViewModeSelected = viewModel::onViewModeSelected,
                onDateSelected = viewModel::onDateSelected,
                onCreateEventClick = {
                    formNonce += 1
                    backStack.add(CalendarDestination.Form(initialDateIso = state.selectedDateIso, nonce = formNonce))
                },
                onOpenScheduleClick = { backStack.add(CalendarDestination.Schedule) },
                onEventClick = { eventId -> backStack.add(CalendarDestination.Detail(eventId)) },
                onTaskClick = onOpenTaskDetail,
                onSubjectClick = onOpenSubjectDetail,
            )
        }

        CalendarDestination.Schedule -> {
            val viewModel: ScheduleViewModel = viewModel(key = "schedule-$userId") {
                ScheduleViewModel(userId, calendarRepository, activePeriodStore)
            }
            val groups by viewModel.scheduleGroups.collectAsState()
            ScheduleScreen(
                groups = groups,
                onBackClick = ::popBack,
                onSubjectClick = onOpenSubjectDetail,
            )
        }

        is CalendarDestination.Detail -> {
            val viewModel: EventDetailViewModel = viewModel(key = "event-detail-$userId-${dest.eventId}") {
                EventDetailViewModel(userId, dest.eventId, calendarRepository)
            }
            val detail by viewModel.detailState.collectAsState()
            LaunchedEffect(viewModel) {
                viewModel.deletedEvents.collect {
                    popBack()
                }
            }
            EventDetailScreen(
                detail = detail,
                onBackClick = ::popBack,
                onToggleTopic = viewModel::toggleTopic,
                onToggleReminder = viewModel::toggleReminder,
                onEditClick = {
                    formNonce += 1
                    backStack.add(CalendarDestination.Form(eventId = dest.eventId, nonce = formNonce))
                },
                onDeleteConfirm = viewModel::deleteEvent,
            )
        }

        is CalendarDestination.Form -> {
            val viewModel: EventFormViewModel = viewModel(key = "event-form-$userId-${dest.eventId ?: "new"}-${dest.nonce}") {
                EventFormViewModel(
                    userId = userId,
                    editingEventId = dest.eventId,
                    initialDateIso = dest.initialDateIso,
                    calendarRepository = calendarRepository,
                    planningRepository = planningRepository,
                    activePeriodStore = activePeriodStore,
                    clock = clock,
                )
            }
            val state by viewModel.state.collectAsState()
            LaunchedEffect(viewModel) {
                viewModel.savedEvents.collect {
                    popBack()
                }
            }
            EventFormScreen(
                state = state,
                onBackClick = ::popBack,
                onEventTypeSelected = viewModel::onEventTypeSelected,
                onTitleChange = viewModel::onTitleChange,
                onSubjectSelected = viewModel::onSubjectSelected,
                onEvaluationSelected = viewModel::onEvaluationSelected,
                onDescriptionChange = viewModel::onDescriptionChange,
                onDateChange = viewModel::onDateChange,
                onStartTimeChange = viewModel::onStartTimeChange,
                onEndTimeChange = viewModel::onEndTimeChange,
                onAllDayChange = viewModel::onAllDayChange,
                onRepeatWeeklyChange = viewModel::onRepeatWeeklyChange,
                onModalitySelected = viewModel::onModalitySelected,
                onLocationChange = viewModel::onLocationChange,
                onSyncGoogleCalendarChange = viewModel::onSyncGoogleCalendarChange,
                onReminderMinutesSelected = viewModel::onReminderMinutesSelected,
                onNewTopicDraftChange = viewModel::onNewTopicDraftChange,
                onAddTopic = viewModel::addTopic,
                onRemoveTopic = viewModel::removeTopic,
                onNewRequirementDraftChange = viewModel::onNewRequirementDraftChange,
                onAddRequirement = viewModel::addRequirement,
                onRemoveRequirement = viewModel::removeRequirement,
                onSaveClick = viewModel::save,
            )
        }
    }
    }
}
