package com.beckarby.daio.core.sync

import com.beckarby.daio.core.network.dto.TaskAttachmentSyncDto
import com.beckarby.daio.core.network.dto.TaskCriterionSyncDto
import com.beckarby.daio.core.network.dto.TaskSyncDto

interface PlanningSyncGateway {
    suspend fun pushTasks(userId: String, tasks: List<TaskSyncDto>)
    suspend fun pullTasks(userId: String, sinceMillis: Long): List<TaskSyncDto>

    suspend fun pushCriteria(userId: String, criteria: List<TaskCriterionSyncDto>)
    suspend fun pullCriteria(userId: String, sinceMillis: Long): List<TaskCriterionSyncDto>

    suspend fun pushAttachments(userId: String, attachments: List<TaskAttachmentSyncDto>)
    suspend fun pullAttachments(userId: String, sinceMillis: Long): List<TaskAttachmentSyncDto>
}

class InMemoryPlanningSyncGateway : PlanningSyncGateway {
    private val tasks = mutableMapOf<String, MutableMap<String, TaskSyncDto>>()
    private val criteria = mutableMapOf<String, MutableMap<String, TaskCriterionSyncDto>>()
    private val attachments = mutableMapOf<String, MutableMap<String, TaskAttachmentSyncDto>>()

    override suspend fun pushTasks(userId: String, tasks: List<TaskSyncDto>) {
        val map = this.tasks.getOrPut(userId) { mutableMapOf() }
        tasks.forEach { dto ->
            val current = map[dto.id]
            if (current == null || dto.updatedAt >= current.updatedAt) map[dto.id] = dto
        }
    }

    override suspend fun pullTasks(userId: String, sinceMillis: Long): List<TaskSyncDto> =
        tasks[userId]?.values?.filter { it.updatedAt > sinceMillis }.orEmpty()

    override suspend fun pushCriteria(userId: String, criteria: List<TaskCriterionSyncDto>) {
        val map = this.criteria.getOrPut(userId) { mutableMapOf() }
        criteria.forEach { dto ->
            val current = map[dto.id]
            if (current == null || dto.updatedAt >= current.updatedAt) map[dto.id] = dto
        }
    }

    override suspend fun pullCriteria(userId: String, sinceMillis: Long): List<TaskCriterionSyncDto> =
        criteria[userId]?.values?.filter { it.updatedAt > sinceMillis }.orEmpty()

    override suspend fun pushAttachments(userId: String, attachments: List<TaskAttachmentSyncDto>) {
        val map = this.attachments.getOrPut(userId) { mutableMapOf() }
        attachments.forEach { dto ->
            val current = map[dto.id]
            if (current == null || dto.updatedAt >= current.updatedAt) map[dto.id] = dto
        }
    }

    override suspend fun pullAttachments(userId: String, sinceMillis: Long): List<TaskAttachmentSyncDto> =
        attachments[userId]?.values?.filter { it.updatedAt > sinceMillis }.orEmpty()

    fun tasksForUser(userId: String): List<TaskSyncDto> =
        tasks[userId]?.values?.toList().orEmpty()
}
