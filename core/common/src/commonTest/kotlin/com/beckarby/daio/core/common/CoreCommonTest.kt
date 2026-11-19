package com.beckarby.daio.core.common

import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CoreCommonTest {
    @Test
    fun uuidGeneratorProducesUniqueIds() {
        val generator = UuidIdGenerator()
        val id1 = generator.nextId()
        val id2 = generator.nextId()
        assertNotEquals(id1, id2)
        assertTrue(id1.length == 36)
    }

    @Test
    fun systemClockReturnsPositiveEpochMillis() {
        val clock = SystemDaioClock()
        assertTrue(clock.nowMillis() > 0L)
    }
}
