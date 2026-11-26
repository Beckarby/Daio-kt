package com.beckarby.daio.feature.academic.domain.repository

import com.beckarby.daio.feature.academic.domain.model.Subject
import kotlinx.coroutines.flow.Flow

data class PeriodSummaryInfo(
    val id: String,
    val name: String,
    val isActive: Boolean,
)

data class PendingTaskSummary(
    val id: String,
    val title: String,
    val subjectCode: String,
    val dueLabel: String,
    val statusLabel: String,
)

data class UpcomingEventSummary(
    val id: String,
    val title: String,
    val typeLabel: String,
    val dateLabel: String,
    val timeLabel: String,
    val locationLabel: String,
)

data class TaskEfficiencySummary(
    val totalTasks: Int,
    val completedTasks: Int,
    val pendingTasks: List<PendingTaskSummary>,
)

data class SummarySnapshot(
    val periods: List<PeriodSummaryInfo>,
    val activeSubjects: List<Subject>,
    val allSubjects: List<Subject>,
    val taskSummary: TaskEfficiencySummary,
    val upcomingEvents: List<UpcomingEventSummary>,
)

interface AcademicSummaryRepository {
    fun observeSummary(userId: String, activePeriodId: String): Flow<SummarySnapshot>
    suspend fun markTaskCompleted(userId: String, taskId: String)
}
