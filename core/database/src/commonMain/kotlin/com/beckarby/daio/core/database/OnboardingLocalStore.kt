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
    private val localOffsetMillisProvider: () -> Long = { 0L },
) {
    fun loadActivePeriod(userId: String): ActivePeriod? {
        val row = database.academicPeriodQueries.selectActiveByUser(userId).executeAsOneOrNull()
            ?: database.academicPeriodQueries.selectAllByUser(userId).executeAsList().firstOrNull()
        val period = row?.let {
            val totalWeeks = it.total_weeks.toInt().coerceAtLeast(1)
            val savedWeek = it.current_week.toInt().coerceIn(1, totalWeeks)
            val now = clock.nowMillis()
            val effectiveWeek = if (it.updated_at > 0L && now > it.updated_at) {
                val offset = localOffsetMillisProvider()
                val elapsedWeeks = elapsedCalendarWeeks(
                    fromMillis = it.updated_at + offset,
                    toMillis = now + offset,
                )
                (savedWeek + elapsedWeeks).coerceIn(1, totalWeeks)
            } else {
                savedWeek
            }
            if (effectiveWeek != savedWeek) {
                database.academicPeriodQueries.upsertLocal(
                    id = it.id,
                    user_id = it.user_id,
                    name = it.name,
                    total_weeks = totalWeeks.toLong(),
                    current_week = effectiveWeek.toLong(),
                    is_active = it.is_active,
                    updated_at = now,
                )
            }
            ActivePeriod(
                id = it.id,
                name = it.name,
                currentWeek = effectiveWeek,
                totalWeeks = totalWeeks,
            )
        }
        activePeriodStore.set(period)
        return period
    }

    fun updateActivePeriod(
        userId: String,
        periodName: String,
        totalWeeks: Int,
        currentWeek: Int,
    ): ActivePeriod? {
        val row = database.academicPeriodQueries.selectActiveByUser(userId).executeAsOneOrNull()
            ?: database.academicPeriodQueries.selectAllByUser(userId).executeAsList().firstOrNull()
            ?: return null
        val safeTotal = totalWeeks.coerceIn(1, 52)
        val safeCurrent = currentWeek.coerceIn(1, safeTotal)
        val safeName = periodName.trim().ifBlank { row.name }
        val now = clock.nowMillis()
        database.academicPeriodQueries.upsertLocal(
            id = row.id,
            user_id = userId,
            name = safeName,
            total_weeks = safeTotal.toLong(),
            current_week = safeCurrent.toLong(),
            is_active = 1L,
            updated_at = now,
        )
        val updated = ActivePeriod(
            id = row.id,
            name = safeName,
            currentWeek = safeCurrent,
            totalWeeks = safeTotal,
        )
        activePeriodStore.set(updated)
        return updated
    }

    fun completeFirstUse(
        userId: String,
        programName: String,
        curriculumName: String,
        periodName: String,
        totalWeeks: Int,
        currentWeek: Int,
        institutionName: String = "",
    ): ActivePeriod {
        val now = clock.nowMillis()
        val curriculumId = idGenerator.nextId()
        val institutionId = idGenerator.nextId()
        val programId = idGenerator.nextId()
        val institutionProgramId = idGenerator.nextId()
        val userProgramId = idGenerator.nextId()
        val periodId = idGenerator.nextId()

        database.transaction {
            database.curriculumQueries.upsertLocal(
                id = curriculumId,
                user_id = userId,
                name = curriculumName.trim(),
                program = programName.trim(),
                institution_name = institutionName.trim(),
                institution_id = institutionId,
                program_id = programId,
                institution_program_id = institutionProgramId,
                user_program_id = userProgramId,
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

    private fun elapsedCalendarWeeks(fromMillis: Long, toMillis: Long): Int {
        val fromMonday = mondayEpochDay(fromMillis)
        val toMonday = mondayEpochDay(toMillis)
        return ((toMonday - fromMonday) / 7L).toInt().coerceAtLeast(0)
    }

    private fun mondayEpochDay(localMillis: Long): Long {
        val day = if (localMillis >= 0L) {
            localMillis / 86_400_000L
        } else {
            (localMillis - 86_400_000L + 1L) / 86_400_000L
        }
        // 1970-01-01 (epoch day 0) was Thursday (ISO day 4: Mon=1..Sun=7).
        val isoDow = (((day + 3L) % 7L) + 7L) % 7L + 1L
        return day - (isoDow - 1L)
    }
}
