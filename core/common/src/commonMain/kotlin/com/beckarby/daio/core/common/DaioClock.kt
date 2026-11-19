package com.beckarby.daio.core.common

/**
 * Abstraction for current UTC epoch milliseconds to allow deterministic testing.
 */
interface DaioClock {
    fun nowMillis(): Long
}

class SystemDaioClock : DaioClock {
    override fun nowMillis(): Long = currentTimeMillis()
}

internal expect fun currentTimeMillis(): Long
