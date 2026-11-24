package com.beckarby.daio.feature.planning

import com.beckarby.daio.feature.planning.domain.model.TaskCriterion
import com.beckarby.daio.feature.planning.domain.model.TaskStatus
import com.beckarby.daio.feature.planning.domain.usecase.TaskStateMachine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TaskStateMachineTest {
    @Test
    fun enforcesValidLifecycleTransitions() {
        assertTrue(TaskStateMachine.canTransition(TaskStatus.Draft, TaskStatus.Pending))
        assertTrue(TaskStateMachine.canTransition(TaskStatus.Pending, TaskStatus.InProgress))
        assertTrue(TaskStateMachine.canTransition(TaskStatus.InProgress, TaskStatus.Delivered))
        assertTrue(TaskStateMachine.canTransition(TaskStatus.Delivered, TaskStatus.Graded))
        assertFalse(TaskStateMachine.canTransition(TaskStatus.Draft, TaskStatus.Graded))

        assertEquals(TaskStatus.Delivered, TaskStateMachine.toggleCompletionTarget(TaskStatus.Pending))
        assertEquals(TaskStatus.Pending, TaskStateMachine.toggleCompletionTarget(TaskStatus.Delivered))
    }

    @Test
    fun validatesRubricWeightSum() {
        val valid = listOf(
            TaskCriterion("1", "Planteamiento", 40.0, 0),
            TaskCriterion("2", "Gráficas", 60.0, 1),
        )
        val invalid = valid + TaskCriterion("3", "Extra", 10.0, 2)

        assertTrue(TaskStateMachine.isRubricWeightValid(valid))
        assertFalse(TaskStateMachine.isRubricWeightValid(invalid))
    }
}
