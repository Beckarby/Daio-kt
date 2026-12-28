package com.beckarby.daio.feature.planning.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.SystemDaioClock
import com.beckarby.daio.core.designsystem.theme.daioSlideSpec
import com.beckarby.daio.core.platform.FilePicker
import com.beckarby.daio.core.platform.createPlatformFilePicker
import com.beckarby.daio.core.platform.currentLocalDateTime
import com.beckarby.daio.feature.planning.domain.repository.PlanningRepository
import com.beckarby.daio.feature.planning.domain.usecase.CalendarEngine
import kotlinx.coroutines.launch
import com.beckarby.daio.feature.planning.presentation.TaskDetailViewModel
import com.beckarby.daio.feature.planning.presentation.TaskFormViewModel
import com.beckarby.daio.feature.planning.presentation.TasksViewModel
import com.beckarby.daio.feature.planning.ui.screens.TaskDetailScreen
import com.beckarby.daio.feature.planning.ui.screens.TaskFormScreen
import com.beckarby.daio.feature.planning.ui.screens.TasksScreen

sealed interface PlanningDestination {
    data object List : PlanningDestination
    data class Detail(val taskId: String) : PlanningDestination
    data class Form(val taskId: String? = null, val nonce: Int = 0) : PlanningDestination
}

/**
 * Self-contained planning flow exposed by `:feature:planning`.
 */
@Composable
fun PlanningFlow(
    userId: String,
    repository: PlanningRepository,
    activePeriodStore: ActivePeriodStore,
    clock: DaioClock = SystemDaioClock(),
    openTaskDetailId: String? = null,
    onTaskDetailConsumed: () -> Unit = {},
    onBackFromInitialDetail: (() -> Unit)? = null,
    filePicker: FilePicker = remember { createPlatformFilePicker() },
    onShareTask: (suspend (taskId: String, toEmail: String) -> String?)? = null,
    onSubScreenChanged: (Boolean) -> Unit = {},
) {
    val backStack = remember(userId, openTaskDetailId, onBackFromInitialDetail) {
        if (openTaskDetailId != null && onBackFromInitialDetail != null) {
            mutableStateListOf<PlanningDestination>(PlanningDestination.Detail(openTaskDetailId))
        } else {
            mutableStateListOf<PlanningDestination>(PlanningDestination.List)
        }
    }
    var formNonce by remember(userId) { mutableStateOf(0) }
    var shareFeedback by remember { mutableStateOf<String?>(null) }
    val current = backStack.lastOrNull() ?: PlanningDestination.List
    val scope = rememberCoroutineScope()

    LaunchedEffect(openTaskDetailId) {
        if (openTaskDetailId != null && onBackFromInitialDetail == null) {
            backStack.clear()
            backStack.add(PlanningDestination.List)
            backStack.add(PlanningDestination.Detail(openTaskDetailId))
            onTaskDetailConsumed()
        }
    }

    LaunchedEffect(current) {
        onSubScreenChanged(current != PlanningDestination.List)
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
            daioSlideSpec(isForward = targetState !is PlanningDestination.List)
        },
        label = "PlanningFlowTransition",
    ) { dest ->
    when (dest) {
        PlanningDestination.List -> {
            val viewModel: TasksViewModel = viewModel(key = "tasks-$userId") {
                TasksViewModel(userId, repository, activePeriodStore, clock)
            }
            val state by viewModel.uiState.collectAsState()
            TasksScreen(
                state = state,
                onFilterSelected = viewModel::onFilterSelected,
                onAddTaskClick = {
                    formNonce += 1
                    backStack.add(PlanningDestination.Form(taskId = null, nonce = formNonce))
                },
                onTaskClick = { taskId -> backStack.add(PlanningDestination.Detail(taskId)) },
                onToggleTaskDone = viewModel::toggleTaskCompletion,
                onEditTaskClick = { taskId ->
                    formNonce += 1
                    backStack.add(PlanningDestination.Form(taskId = taskId, nonce = formNonce))
                },
                onDeleteTaskConfirm = viewModel::deleteTask,
            )
        }

        is PlanningDestination.Detail -> {
            val viewModel: TaskDetailViewModel = viewModel(key = "task-detail-$userId-${dest.taskId}") {
                TaskDetailViewModel(userId, dest.taskId, repository)
            }
            val detail by viewModel.detailState.collectAsState()
            val gradeDialog by viewModel.gradeDialog.collectAsState()
            val taskLogs by remember(userId, dest.taskId) {
                repository.observeTaskLogs(userId, dest.taskId)
            }.collectAsState(initial = emptyList())

            LaunchedEffect(viewModel) {
                viewModel.deletedEvents.collect {
                    popBack()
                }
            }

            TaskDetailScreen(
                detail = detail,
                gradeDialog = gradeDialog,
                onBackClick = ::popBack,
                onMarkDeliveredClick = viewModel::markDelivered,
                onOpenGradeDialogClick = viewModel::openGradeDialog,
                onReopenPendingClick = viewModel::reopenPending,
                onEditClick = {
                    formNonce += 1
                    backStack.add(PlanningDestination.Form(taskId = dest.taskId, nonce = formNonce))
                },
                onDeleteConfirm = viewModel::deleteTask,
                onGradeTextChange = viewModel::onGradeTextChange,
                onGradeDismiss = viewModel::dismissGradeDialog,
                onGradeConfirm = viewModel::submitGrade,
                taskLogs = taskLogs,
                onAddTaskLogClick = {
                    val iso = if (clock is SystemDaioClock) {
                        val local = currentLocalDateTime()
                        val hh = local.hour.toString().padStart(2, '0')
                        val mm = local.minute.toString().padStart(2, '0')
                        "${CalendarEngine.formatIso(local.year, local.month, local.day)}T$hh:$mm:00"
                    } else {
                        val millis = clock.nowMillis()
                        val epochDays = millis.floorDiv(86_400_000L)
                        val (y, m, d) = CalendarEngine.fromEpochDays(epochDays)
                        val secs = ((millis % 86_400_000L) + 86_400_000L) % 86_400_000L / 1000L
                        val hh = (secs / 3600L).toInt().toString().padStart(2, '0')
                        val mm = ((secs % 3600L) / 60L).toInt().toString().padStart(2, '0')
                        "${CalendarEngine.formatIso(y, m, d)}T$hh:$mm:00"
                    }
                    scope.launch {
                        repository.addTaskLog(userId, dest.taskId, iso, iso)
                    }
                },
                onDeleteTaskLogClick = { logId ->
                    scope.launch {
                        repository.deleteTaskLog(userId, logId)
                    }
                },
                onShareTaskClick = onShareTask?.let { share ->
                    { toEmail ->
                        scope.launch {
                            shareFeedback = share(dest.taskId, toEmail)
                        }
                    }
                },
            )
        }

        is PlanningDestination.Form -> {
            val viewModel: TaskFormViewModel = viewModel(key = "task-form-$userId-${dest.taskId ?: "new"}-${dest.nonce}") {
                TaskFormViewModel(userId, dest.taskId, repository, activePeriodStore, clock)
            }
            val state by viewModel.state.collectAsState()

            LaunchedEffect(viewModel) {
                viewModel.savedEvents.collect {
                    popBack()
                }
            }

            TaskFormScreen(
                state = state,
                onBackClick = ::popBack,
                onTitleChange = viewModel::onTitleChange,
                onSubjectSelected = viewModel::onSubjectSelected,
                onDescriptionChange = viewModel::onDescriptionChange,
                onModalitySelected = viewModel::onModalitySelected,
                onTeamSizeChange = viewModel::onTeamSizeChange,
                onDueDateChange = viewModel::onDueDateChange,
                onDueTimeChange = viewModel::onDueTimeChange,
                onWeightChange = viewModel::onWeightTextChange,
                onPrioritySelected = viewModel::onPrioritySelected,
                onAddCriterion = viewModel::addCriterion,
                onUpdateCriterion = viewModel::updateCriterion,
                onRemoveCriterion = viewModel::removeCriterion,
                onAddAttachment = {
                    scope.launch {
                        val picked = filePicker.pickFile()
                        if (picked != null) {
                            viewModel.addSampleAttachment(
                                fileName = picked.name,
                                metaLabel = picked.formattedSize(),
                            )
                        }
                    }
                },
                onRemoveAttachment = viewModel::removeAttachment,
                onRemind1dChange = viewModel::onRemind1dChange,
                onRemind2hChange = viewModel::onRemind2hChange,
                onSaveClick = viewModel::save,
            )
        }
    }
    }

    val feedback = shareFeedback
    if (feedback != null) {
        AlertDialog(
            onDismissRequest = { shareFeedback = null },
            title = { Text("Aviso") },
            text = { Text(feedback) },
            confirmButton = {
                TextButton(onClick = { shareFeedback = null }) { Text("Cerrar") }
            },
        )
    }
}
