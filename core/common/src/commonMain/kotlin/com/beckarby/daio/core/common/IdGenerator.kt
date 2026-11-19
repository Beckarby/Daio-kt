package com.beckarby.daio.core.common

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Generates client-side unique identifiers for offline-first entities.
 */
interface IdGenerator {
    fun nextId(): String
}

@OptIn(ExperimentalUuidApi::class)
class UuidIdGenerator : IdGenerator {
    override fun nextId(): String = Uuid.random().toString()
}
