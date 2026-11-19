package com.beckarby.daio.core.sync

import com.beckarby.daio.core.network.dto.TeacherSyncDto

interface TeacherSyncGateway {
    suspend fun pushTeachers(userId: String, teachers: List<TeacherSyncDto>)
    suspend fun pullTeachers(userId: String, sinceMillis: Long): List<TeacherSyncDto>
}

class InMemoryTeacherSyncGateway : TeacherSyncGateway {
    private val serverRecords = mutableMapOf<String, MutableMap<String, TeacherSyncDto>>()

    override suspend fun pushTeachers(userId: String, teachers: List<TeacherSyncDto>) {
        val userMap = serverRecords.getOrPut(userId) { mutableMapOf() }
        teachers.forEach { incoming ->
            val current = userMap[incoming.id]
            if (current == null || incoming.updatedAt >= current.updatedAt) {
                userMap[incoming.id] = incoming
            }
        }
    }

    override suspend fun pullTeachers(userId: String, sinceMillis: Long): List<TeacherSyncDto> {
        return serverRecords[userId]
            ?.values
            ?.filter { it.updatedAt > sinceMillis }
            .orEmpty()
    }

    fun snapshotForUser(userId: String): List<TeacherSyncDto> =
        serverRecords[userId]?.values?.toList().orEmpty()
}
