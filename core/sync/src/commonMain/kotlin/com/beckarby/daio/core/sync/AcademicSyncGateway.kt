package com.beckarby.daio.core.sync

import com.beckarby.daio.core.network.dto.EvaluationSyncDto
import com.beckarby.daio.core.network.dto.ScheduleBlockSyncDto
import com.beckarby.daio.core.network.dto.SubjectSyncDto

interface AcademicSyncGateway {
    suspend fun pushSubjects(userId: String, subjects: List<SubjectSyncDto>)
    suspend fun pullSubjects(userId: String, sinceMillis: Long): List<SubjectSyncDto>

    suspend fun pushScheduleBlocks(userId: String, blocks: List<ScheduleBlockSyncDto>)
    suspend fun pullScheduleBlocks(userId: String, sinceMillis: Long): List<ScheduleBlockSyncDto>

    suspend fun pushEvaluations(userId: String, evaluations: List<EvaluationSyncDto>)
    suspend fun pullEvaluations(userId: String, sinceMillis: Long): List<EvaluationSyncDto>
}

class InMemoryAcademicSyncGateway : AcademicSyncGateway {
    private val subjects = mutableMapOf<String, MutableMap<String, SubjectSyncDto>>()
    private val blocks = mutableMapOf<String, MutableMap<String, ScheduleBlockSyncDto>>()
    private val evaluations = mutableMapOf<String, MutableMap<String, EvaluationSyncDto>>()

    override suspend fun pushSubjects(userId: String, subjects: List<SubjectSyncDto>) {
        val map = this.subjects.getOrPut(userId) { mutableMapOf() }
        subjects.forEach { dto ->
            val current = map[dto.id]
            if (current == null || dto.updatedAt >= current.updatedAt) map[dto.id] = dto
        }
    }

    override suspend fun pullSubjects(userId: String, sinceMillis: Long): List<SubjectSyncDto> =
        subjects[userId]?.values?.filter { it.updatedAt > sinceMillis }.orEmpty()

    override suspend fun pushScheduleBlocks(userId: String, blocks: List<ScheduleBlockSyncDto>) {
        val map = this.blocks.getOrPut(userId) { mutableMapOf() }
        blocks.forEach { dto ->
            val current = map[dto.id]
            if (current == null || dto.updatedAt >= current.updatedAt) map[dto.id] = dto
        }
    }

    override suspend fun pullScheduleBlocks(userId: String, sinceMillis: Long): List<ScheduleBlockSyncDto> =
        blocks[userId]?.values?.filter { it.updatedAt > sinceMillis }.orEmpty()

    override suspend fun pushEvaluations(userId: String, evaluations: List<EvaluationSyncDto>) {
        val map = this.evaluations.getOrPut(userId) { mutableMapOf() }
        evaluations.forEach { dto ->
            val current = map[dto.id]
            if (current == null || dto.updatedAt >= current.updatedAt) map[dto.id] = dto
        }
    }

    override suspend fun pullEvaluations(userId: String, sinceMillis: Long): List<EvaluationSyncDto> =
        evaluations[userId]?.values?.filter { it.updatedAt > sinceMillis }.orEmpty()

    fun subjectsForUser(userId: String): List<SubjectSyncDto> =
        subjects[userId]?.values?.toList().orEmpty()

    fun blocksForUser(userId: String): List<ScheduleBlockSyncDto> =
        blocks[userId]?.values?.toList().orEmpty()
}
