package com.beckarby.daio.feature.planning.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.IdGenerator
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.database.Subject as DbSubject
import com.beckarby.daio.core.database.Task as DbTask
import com.beckarby.daio.core.database.Task_attachment as DbAttachment
import com.beckarby.daio.core.database.Task_criterion as DbCriterion
import com.beckarby.daio.core.platform.Notifier
import com.beckarby.daio.core.platform.ReminderScheduler
import com.beckarby.daio.core.sync.SyncEngine
import com.beckarby.daio.feature.planning.domain.model.SubjectOption
import com.beckarby.daio.feature.planning.domain.model.Task
import com.beckarby.daio.feature.planning.domain.model.TaskAttachment
import com.beckarby.daio.feature.planning.domain.model.TaskCriterion
import com.beckarby.daio.feature.planning.domain.model.TaskModality
import com.beckarby.daio.feature.planning.domain.model.TaskPriority
import com.beckarby.daio.feature.planning.domain.model.TaskStatus
import com.beckarby.daio.feature.planning.domain.repository.PlanningRepository
import com.beckarby.daio.feature.planning.domain.repository.SaveTaskInput
import com.beckarby.daio.feature.planning.domain.repository.TaskLogEntry
import com.beckarby.daio.feature.planning.domain.usecase.TaskStateMachine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlPlanningRepository(
    private val database: DaioDatabase,
    private val idGenerator: IdGenerator,
    private val clock: DaioClock,
    private val syncEngine: SyncEngine? = null,
    private val notifier: Notifier? = null,
) : PlanningRepository {

    override fun observeSubjectOptions(userId: String, periodId: String): Flow<List<SubjectOption>> =
        database.subjectQueries.selectActiveSubjectsByPeriod(userId, periodId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { SubjectOption(id = it.id, code = it.code, name = it.name) }
            }

    override fun observeTasks(userId: String, periodId: String): Flow<List<Task>> =
        combine(
            database.taskQueries.selectActiveTasksByPeriod(userId, periodId)
                .asFlow().mapToList(Dispatchers.Default),
            database.subjectQueries.selectActiveSubjectsByPeriod(userId, periodId)
                .asFlow().mapToList(Dispatchers.Default),
            database.taskQueries.selectAllActiveCriteriaByUser(userId)
                .asFlow().mapToList(Dispatchers.Default),
            database.taskQueries.selectAllActiveAttachmentsByUser(userId)
                .asFlow().mapToList(Dispatchers.Default),
        ) { tasks, subjects, criteria, attachments ->
            val subjectsById = subjects.associateBy { it.id }
            val criteriaByTask = criteria.groupBy { it.task_id }
            val attachmentsByTask = attachments.groupBy { it.task_id }
            tasks.map { task ->
                mapTask(
                    task = task,
                    subject = task.subject_id?.let { subjectsById[it] },
                    criteria = criteriaByTask[task.id].orEmpty(),
                    attachments = attachmentsByTask[task.id].orEmpty(),
                )
            }
        }

    override fun observeTask(userId: String, taskId: String): Flow<Task?> =
        combine(
            database.taskQueries.selectTaskById(taskId)
                .asFlow().mapToOneOrNull(Dispatchers.Default),
            database.taskQueries.selectActiveCriteriaByTask(taskId)
                .asFlow().mapToList(Dispatchers.Default),
            database.taskQueries.selectActiveAttachmentsByTask(taskId)
                .asFlow().mapToList(Dispatchers.Default),
        ) { task, criteria, attachments ->
            task?.let {
                val subject = it.subject_id?.let { sid ->
                    database.subjectQueries.selectSubjectById(sid).executeAsOneOrNull()
                }
                mapTask(it, subject, criteria, attachments)
            }
        }.flowOn(Dispatchers.Default)

    override suspend fun saveTask(userId: String, input: SaveTaskInput): AppResult<String> =
        withContext(Dispatchers.Default) {
            saveTaskInternal(userId, input)
        }

    private suspend fun saveTaskInternal(userId: String, input: SaveTaskInput): AppResult<String> {
        val trimmedTitle = input.title.trim()
        val errors = buildMap {
            if (trimmedTitle.length < 2) put("title", "Ingresa el título de la tarea")
            if (input.criteria.sumOf { it.weightPercent } > 100.01) {
                put("criteria", "La suma de criterios de la rúbrica no puede superar 100 %")
            }
        }
        if (errors.isNotEmpty()) {
            return AppResult.Failure(AppError.Validation(fieldErrors = errors))
        }

        val now = clock.nowMillis()
        val taskId = input.taskId ?: idGenerator.nextId()
        val existing = input.taskId?.let {
            database.taskQueries.selectTaskById(it).executeAsOneOrNull()
        }
        val resolvedStatus = when {
            input.isDraft -> TaskStatus.Draft
            existing != null && existing.status != TaskStatus.Draft.name ->
                TaskStatus.fromStorage(existing.status)
            else -> TaskStatus.Pending
        }

        val resolvedTeamSize = when (input.modality) {
            TaskModality.Individual -> 1
            TaskModality.Pair -> 2
            TaskModality.Team -> input.teamSize.coerceAtLeast(3)
        }

        database.transaction {
            database.taskQueries.upsertTaskLocal(
                id = taskId,
                user_id = userId,
                period_id = input.periodId,
                subject_id = input.subjectId,
                title = trimmedTitle,
                description = input.description.trim(),
                modality = input.modality.name,
                team_size = resolvedTeamSize.toLong(),
                due_date = input.dueDate.trim(),
                due_time = input.dueTime.trim(),
                weight_percent = input.weightPercent.coerceIn(0.0, 100.0),
                priority = input.priority.name,
                status = resolvedStatus.name,
                grade = existing?.grade,
                is_draft = if (input.isDraft) 1L else 0L,
                remind_1d_before = if (input.remind1dBefore) 1L else 0L,
                remind_2h_before = if (input.remind2hBefore) 1L else 0L,
                updated_at = now,
            )

            database.taskQueries.softDeleteCriteriaByTask(
                deleted_at = now,
                updated_at = now,
                task_id = taskId,
            )
            input.criteria.forEachIndexed { index, criterion ->
                database.taskQueries.upsertTaskCriterionLocal(
                    id = criterion.id ?: idGenerator.nextId(),
                    user_id = userId,
                    task_id = taskId,
                    description = criterion.description.trim(),
                    weight_percent = criterion.weightPercent,
                    position = index.toLong(),
                    updated_at = now,
                )
            }

            database.taskQueries.softDeleteAttachmentsByTask(
                deleted_at = now,
                updated_at = now,
                task_id = taskId,
            )
            input.attachments.forEachIndexed { index, attachment ->
                database.taskQueries.upsertTaskAttachmentLocal(
                    id = attachment.id ?: idGenerator.nextId(),
                    user_id = userId,
                    task_id = taskId,
                    file_name = attachment.fileName.trim(),
                    meta_label = attachment.metaLabel.trim(),
                    position = index.toLong(),
                    updated_at = now,
                )
            }
        }

        syncEngine?.refreshPendingStatus(userId)
        notifier?.let { n ->
            val isActive = !input.isDraft &&
                (resolvedStatus == TaskStatus.Pending || resolvedStatus == TaskStatus.InProgress)
            ReminderScheduler.scheduleTaskReminders(
                notifier = n,
                taskId = taskId,
                title = input.title.trim(),
                dueDate = input.dueDate.trim(),
                dueTime = input.dueTime.trim(),
                remind1dBefore = input.remind1dBefore,
                remind2hBefore = input.remind2hBefore,
                isActive = isActive,
                nowMillis = now,
            )
        }
        return AppResult.Success(taskId)
    }

    override suspend fun transitionStatus(
        userId: String,
        taskId: String,
        targetStatus: TaskStatus,
        grade: Double?,
    ): AppResult<Unit> = withContext(Dispatchers.Default) {
        val currentRow = database.taskQueries.selectTaskById(taskId).executeAsOneOrNull()
            ?: return@withContext AppResult.Failure(AppError.Unknown("Tarea no encontrada"))
        val currentStatus = TaskStatus.fromStorage(currentRow.status)
        if (!TaskStateMachine.canTransition(currentStatus, targetStatus)) {
            return@withContext AppResult.Failure(
                AppError.Validation(message = "Transición de estado no válida"),
            )
        }

        val resolvedGrade = when (targetStatus) {
            TaskStatus.Graded -> grade
            TaskStatus.Pending, TaskStatus.InProgress, TaskStatus.Draft -> null
            TaskStatus.Delivered -> currentRow.grade
        }

        database.taskQueries.updateTaskStatusLocal(
            status = targetStatus.name,
            grade = resolvedGrade,
            updated_at = clock.nowMillis(),
            id = taskId,
        )
        notifier?.let { n ->
            val isActive = currentRow.is_draft == 0L &&
                (targetStatus == TaskStatus.Pending || targetStatus == TaskStatus.InProgress)
            ReminderScheduler.scheduleTaskReminders(
                notifier = n,
                taskId = taskId,
                title = currentRow.title,
                dueDate = currentRow.due_date,
                dueTime = currentRow.due_time,
                remind1dBefore = currentRow.remind_1d_before != 0L,
                remind2hBefore = currentRow.remind_2h_before != 0L,
                isActive = isActive,
                nowMillis = clock.nowMillis(),
            )
        }
        syncEngine?.refreshPendingStatus(userId)
        AppResult.Success(Unit)
    }

    override suspend fun deleteTask(userId: String, taskId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            val now = clock.nowMillis()
            database.transaction {
                database.taskQueries.softDeleteCriteriaByTask(
                    deleted_at = now,
                    updated_at = now,
                    task_id = taskId,
                )
                database.taskQueries.softDeleteAttachmentsByTask(
                    deleted_at = now,
                    updated_at = now,
                    task_id = taskId,
                )
                database.taskQueries.softDeleteTask(
                    deleted_at = now,
                    updated_at = now,
                    id = taskId,
                )
            }
            notifier?.let { ReminderScheduler.cancelTaskReminders(it, taskId) }
            syncEngine?.refreshPendingStatus(userId)
            AppResult.Success(Unit)
        }

    override fun observeTaskLogs(userId: String, taskId: String): Flow<List<TaskLogEntry>> =
        database.taskQueries.selectLogsByTask(userId, taskId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map {
                    TaskLogEntry(
                        id = it.id,
                        taskId = it.task_id,
                        logDate = it.log_date,
                        doneAt = it.done_at,
                    )
                }
            }

    override suspend fun addTaskLog(
        userId: String,
        taskId: String,
        logDate: String,
        doneAt: String?,
    ): AppResult<String> = withContext(Dispatchers.Default) {
        val id = idGenerator.nextId()
        val now = clock.nowMillis()
        database.taskQueries.upsertTaskLogLocal(
            id = id,
            user_id = userId,
            task_id = taskId,
            log_date = logDate,
            done_at = doneAt,
            updated_at = now,
        )
        syncEngine?.refreshPendingStatus(userId)
        AppResult.Success(id)
    }

    override suspend fun deleteTaskLog(userId: String, logId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            val now = clock.nowMillis()
            database.taskQueries.softDeleteTaskLog(now, now, logId)
            syncEngine?.refreshPendingStatus(userId)
            AppResult.Success(Unit)
        }

    private fun mapTask(
        task: DbTask,
        subject: DbSubject?,
        criteria: List<DbCriterion>,
        attachments: List<DbAttachment>,
    ): Task = Task(
        id = task.id,
        periodId = task.period_id,
        subject = subject?.let { SubjectOption(it.id, it.code, it.name) },
        title = task.title,
        description = task.description,
        modality = TaskModality.fromStorage(task.modality),
        teamSize = task.team_size.toInt(),
        dueDate = task.due_date,
        dueTime = task.due_time,
        weightPercent = task.weight_percent,
        priority = TaskPriority.fromStorage(task.priority),
        status = TaskStatus.fromStorage(task.status),
        grade = task.grade,
        isDraft = task.is_draft != 0L,
        remind1dBefore = task.remind_1d_before != 0L,
        remind2hBefore = task.remind_2h_before != 0L,
        criteria = criteria.map {
            TaskCriterion(
                id = it.id,
                description = it.description,
                weightPercent = it.weight_percent,
                position = it.position.toInt(),
            )
        },
        attachments = attachments.map {
            TaskAttachment(
                id = it.id,
                fileName = it.file_name,
                metaLabel = it.meta_label,
                position = it.position.toInt(),
            )
        },
    )
}
