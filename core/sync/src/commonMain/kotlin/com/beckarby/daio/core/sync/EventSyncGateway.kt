package com.beckarby.daio.core.sync

import com.beckarby.daio.core.network.dto.EventRequirementSyncDto
import com.beckarby.daio.core.network.dto.EventSyncDto
import com.beckarby.daio.core.network.dto.EventTopicSyncDto

interface EventSyncGateway {
    suspend fun pushEvents(userId: String, events: List<EventSyncDto>)
    suspend fun pullEvents(userId: String, sinceMillis: Long): List<EventSyncDto>

    suspend fun pushTopics(userId: String, topics: List<EventTopicSyncDto>)
    suspend fun pullTopics(userId: String, sinceMillis: Long): List<EventTopicSyncDto>

    suspend fun pushRequirements(userId: String, requirements: List<EventRequirementSyncDto>)
    suspend fun pullRequirements(userId: String, sinceMillis: Long): List<EventRequirementSyncDto>
}

class InMemoryEventSyncGateway : EventSyncGateway {
    private val events = mutableMapOf<String, MutableMap<String, EventSyncDto>>()
    private val topics = mutableMapOf<String, MutableMap<String, EventTopicSyncDto>>()
    private val requirements = mutableMapOf<String, MutableMap<String, EventRequirementSyncDto>>()

    override suspend fun pushEvents(userId: String, events: List<EventSyncDto>) {
        val map = this.events.getOrPut(userId) { mutableMapOf() }
        events.forEach { dto ->
            val current = map[dto.id]
            if (current == null || dto.updatedAt >= current.updatedAt) map[dto.id] = dto
        }
    }

    override suspend fun pullEvents(userId: String, sinceMillis: Long): List<EventSyncDto> =
        events[userId]?.values?.filter { it.updatedAt > sinceMillis }.orEmpty()

    override suspend fun pushTopics(userId: String, topics: List<EventTopicSyncDto>) {
        val map = this.topics.getOrPut(userId) { mutableMapOf() }
        topics.forEach { dto ->
            val current = map[dto.id]
            if (current == null || dto.updatedAt >= current.updatedAt) map[dto.id] = dto
        }
    }

    override suspend fun pullTopics(userId: String, sinceMillis: Long): List<EventTopicSyncDto> =
        topics[userId]?.values?.filter { it.updatedAt > sinceMillis }.orEmpty()

    override suspend fun pushRequirements(userId: String, requirements: List<EventRequirementSyncDto>) {
        val map = this.requirements.getOrPut(userId) { mutableMapOf() }
        requirements.forEach { dto ->
            val current = map[dto.id]
            if (current == null || dto.updatedAt >= current.updatedAt) map[dto.id] = dto
        }
    }

    override suspend fun pullRequirements(userId: String, sinceMillis: Long): List<EventRequirementSyncDto> =
        requirements[userId]?.values?.filter { it.updatedAt > sinceMillis }.orEmpty()
}
