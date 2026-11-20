package com.beckarby.daio.core.common

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Global active academic period shared across features without coupling them.
 */
data class ActivePeriod(
    val id: String,
    val name: String,
    val currentWeek: Int,
    val totalWeeks: Int,
)

class ActivePeriodStore(initial: ActivePeriod? = null) {
    private val _activePeriod = MutableStateFlow(initial)
    val activePeriod: StateFlow<ActivePeriod?> = _activePeriod.asStateFlow()

    fun set(period: ActivePeriod?) {
        _activePeriod.value = period
    }
}
