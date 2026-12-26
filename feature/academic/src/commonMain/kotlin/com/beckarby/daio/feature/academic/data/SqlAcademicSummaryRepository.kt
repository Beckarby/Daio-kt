package com.beckarby.daio.feature.academic.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.SystemDaioClock
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.platform.currentLocalDateTime
import com.beckarby.daio.core.sync.SyncEngine
import com.beckarby.daio.feature.academic.domain.repository.AcademicRepository
import com.beckarby.daio.feature.academic.domain.repository.AcademicSummaryRepository
import com.beckarby.daio.feature.academic.domain.repository.PendingTaskSummary
import com.beckarby.daio.feature.academic.domain.repository.PeriodSummaryInfo
import com.beckarby.daio.feature.academic.domain.repository.SummarySnapshot
import com.beckarby.daio.feature.academic.domain.repository.TaskEfficiencySummary
import com.beckarby.daio.feature.academic.domain.repository.UpcomingEventSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

class SqlAcademicSummaryRepository(
    private val database: DaioDatabase,
    private val academicRepository: AcademicRepository,
    private val clock: DaioClock,
    private val syncEngine: SyncEngine? = null,
) : AcademicSummaryRepository {

    override fun observeSummary(userId: String, activePeriodId: String): Flow<SummarySnapshot> =
        combine(
            database.academicPeriodQueries.selectAllByUser(userId)
                .asFlow().mapToList(Dispatchers.Default),
            academicRepository.observeAllSubjects(userId),
            database.taskQueries.selectActiveTasksByPeriod(userId, activePeriodId)
                .asFlow().mapToList(Dispatchers.Default),
            database.eventQueries.selectActiveEventsByPeriod(userId, activePeriodId)
                .asFlow().mapToList(Dispatchers.Default),
        ) { periods, allSubjects, tasks, events ->
            val periodInfos = periods.map {
                PeriodSummaryInfo(id = it.id, name = it.name, isActive = it.is_active != 0L)
            }
            val activeSubjects = allSubjects.filter { it.periodId == activePeriodId }
            val subjectsByCode = activeSubjects.associateBy { it.id }

            val nonDraftTasks = tasks.filter { it.is_draft == 0L }
            val completedCount = nonDraftTasks.count {
                it.status == "Delivered" || it.status == "Graded"
            }
            val pending = nonDraftTasks
                .filter { it.status != "Delivered" && it.status != "Graded" }
                .take(5)
                .map { task ->
                    val subjCode = task.subject_id?.let { subjectsByCode[it]?.code } ?: "GENERAL"
                    val due = listOf(task.due_date, task.due_time)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    PendingTaskSummary(
                        id = task.id,
                        title = task.title,
                        subjectCode = subjCode,
                        dueLabel = due.ifBlank { "Sin fecha" },
                        statusLabel = if (task.status == "InProgress") "EN CURSO" else "PENDIENTE",
                    )
                }

            val todayIso = if (clock is SystemDaioClock) {
                val local = currentLocalDateTime()
                "${local.year.toString().padStart(4, '0')}-${local.month.toString().padStart(2, '0')}-${local.day.toString().padStart(2, '0')}"
            } else {
                val epochDays = clock.nowMillis().floorDiv(86_400_000L)
                val z = epochDays + 719_468L
                val era = (if (z >= 0) z else z - 146_096L) / 146_097L
                val doe = z - era * 146_097L
                val yoe = (doe - doe / 1_460L + doe / 36_524L - doe / 146_096L) / 365L
                val y = yoe + era * 400L
                val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
                val mp = (5L * doy + 2L) / 153L
                val d = (doy - (153L * mp + 2L) / 5L + 1L).toInt()
                val m = (mp + (if (mp < 10L) 3L else -9L)).toInt()
                val year = (y + (if (m <= 2) 1L else 0L)).toInt()
                "${year.toString().padStart(4, '0')}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
            }
            val upcoming = events
                .filter { it.event_date >= todayIso }
                .take(4)
                .map { evt ->
                val typeLabel = when (evt.event_type) {
                    "PartialExam" -> "Examen Parcial"
                    "FinalExam" -> "Examen Final"
                    "Lab" -> "Sesión Práctica"
                    "Presentation" -> "Exposición"
                    "StudySession" -> "Sesión de Estudio"
                    else -> "Evento"
                }
                UpcomingEventSummary(
                    id = evt.id,
                    title = evt.title,
                    typeLabel = typeLabel,
                    dateLabel = evt.event_date,
                    timeLabel = if (evt.is_all_day != 0L) "Todo el día" else "${evt.start_time} - ${evt.end_time}",
                    locationLabel = evt.location.ifBlank { "Sin ubicación" },
                )
            }

            SummarySnapshot(
                periods = periodInfos,
                activeSubjects = activeSubjects,
                allSubjects = allSubjects,
                taskSummary = TaskEfficiencySummary(
                    totalTasks = nonDraftTasks.size,
                    completedTasks = completedCount,
                    pendingTasks = pending,
                ),
                upcomingEvents = upcoming,
            )
        }

    override suspend fun markTaskCompleted(userId: String, taskId: String) {
        withContext(Dispatchers.Default) {
            database.taskQueries.updateTaskStatusLocal(
                status = "Delivered",
                grade = null,
                updated_at = clock.nowMillis(),
                id = taskId,
            )
            syncEngine?.refreshPendingStatus(userId)
        }
    }
}
