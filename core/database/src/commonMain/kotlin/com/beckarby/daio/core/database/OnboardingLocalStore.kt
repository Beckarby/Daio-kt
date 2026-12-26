package com.beckarby.daio.core.database

import com.beckarby.daio.core.common.ActivePeriod
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.IdGenerator

class OnboardingLocalStore(
    private val database: DaioDatabase,
    private val activePeriodStore: ActivePeriodStore,
    private val idGenerator: IdGenerator,
    private val clock: DaioClock,
) {
    fun loadActivePeriod(userId: String): ActivePeriod? {
        val row = database.academicPeriodQueries.selectActiveByUser(userId).executeAsOneOrNull()
            ?: database.academicPeriodQueries.selectAllByUser(userId).executeAsList().firstOrNull()
        val period = row?.let {
            ActivePeriod(
                id = it.id,
                name = it.name,
                currentWeek = it.current_week.toInt(),
                totalWeeks = it.total_weeks.toInt(),
            )
        }
        activePeriodStore.set(period)
        return period
    }

    fun completeFirstUse(
        userId: String,
        programName: String,
        curriculumName: String,
        periodName: String,
        totalWeeks: Int,
        currentWeek: Int,
    ): ActivePeriod {
        val now = clock.nowMillis()
        val curriculumId = idGenerator.nextId()
        val periodId = idGenerator.nextId()

        database.transaction {
            database.curriculumQueries.upsertLocal(
                id = curriculumId,
                user_id = userId,
                name = curriculumName.trim(),
                program = programName.trim(),
                updated_at = now,
            )
            database.academicPeriodQueries.deactivateAllForUser(
                updated_at = now,
                user_id = userId,
            )
            database.academicPeriodQueries.upsertLocal(
                id = periodId,
                user_id = userId,
                name = periodName.trim(),
                total_weeks = totalWeeks.toLong(),
                current_week = currentWeek.toLong(),
                is_active = 1L,
                updated_at = now,
            )
        }

        val active = ActivePeriod(
            id = periodId,
            name = periodName.trim(),
            currentWeek = currentWeek.coerceIn(1, totalWeeks),
            totalWeeks = totalWeeks,
        )
        activePeriodStore.set(active)
        return active
    }
}
