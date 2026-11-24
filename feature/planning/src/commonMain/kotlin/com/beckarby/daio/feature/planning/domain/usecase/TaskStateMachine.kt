package com.beckarby.daio.feature.planning.domain.usecase

import com.beckarby.daio.feature.planning.domain.model.TaskCriterion
import com.beckarby.daio.feature.planning.domain.model.TaskStatus

/**
 * Pure domain state machine for task lifecycle and rubric validation.
 */
object TaskStateMachine {
    fun canTransition(from: TaskStatus, to: TaskStatus): Boolean = when (from) {
        TaskStatus.Draft -> to == TaskStatus.Pending || to == TaskStatus.Draft
        TaskStatus.Pending -> to == TaskStatus.InProgress || to == TaskStatus.Delivered || to == TaskStatus.Pending
        TaskStatus.InProgress -> to == TaskStatus.Pending || to == TaskStatus.Delivered || to == TaskStatus.InProgress
        TaskStatus.Delivered -> to == TaskStatus.Graded || to == TaskStatus.Pending || to == TaskStatus.Delivered
        TaskStatus.Graded -> to == TaskStatus.Pending || to == TaskStatus.Graded
    }

    fun toggleCompletionTarget(current: TaskStatus): TaskStatus = when (current) {
        TaskStatus.Delivered, TaskStatus.Graded -> TaskStatus.Pending
        TaskStatus.Draft, TaskStatus.Pending, TaskStatus.InProgress -> TaskStatus.Delivered
    }

    fun isRubricWeightValid(criteria: List<TaskCriterion>): Boolean =
        criteria.sumOf { it.weightPercent } <= 100.01
}
