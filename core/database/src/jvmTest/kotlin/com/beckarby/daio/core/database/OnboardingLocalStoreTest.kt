package com.beckarby.daio.core.database

import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.UuidIdGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class OnboardingLocalStoreTest {
    private class MutableClock(var millis: Long) : DaioClock {
        override fun nowMillis(): Long = millis
    }

    @Test
    fun completesFirstUseAndPersistsActivePeriod() {
        val driver = createInMemoryDriver()
        val database = createDaioDatabase(driver)
        val store = ActivePeriodStore()
        val onboarding = OnboardingLocalStore(
            database = database,
            activePeriodStore = store,
            idGenerator = UuidIdGenerator(),
            clock = MutableClock(10_000L),
        )

        val userId = "user-1"
        assertNull(onboarding.loadActivePeriod(userId))

        val saved = onboarding.completeFirstUse(
            userId = userId,
            programName = "Ingeniería en Computación",
            curriculumName = "Pensum 2024",
            periodName = "Semestre 2025-I",
            totalWeeks = 18,
            currentWeek = 3,
        )

        assertEquals("Semestre 2025-I", saved.name)
        assertEquals(3, store.activePeriod.value?.currentWeek)
        assertNotNull(onboarding.loadActivePeriod(userId))
        assertEquals(1, database.curriculumQueries.selectActiveByUser(userId).executeAsList().size)
        driver.close()
    }

    @Test
    fun loadActivePeriodAutomaticallyAdvancesWeekEachMondayAndClampsToTotalWeeks() {
        val driver = createInMemoryDriver()
        val database = createDaioDatabase(driver)
        val store = ActivePeriodStore()
        // 1970-01-04 (Sunday) 12:00 UTC -> epoch day 3
        val sundayNoon = 3L * 86_400_000L + 12L * 3_600_000L
        val clock = MutableClock(sundayNoon)
        val onboarding = OnboardingLocalStore(
            database = database,
            activePeriodStore = store,
            idGenerator = UuidIdGenerator(),
            clock = clock,
        )

        val userId = "user-1"
        onboarding.completeFirstUse(
            userId = userId,
            programName = "Ingeniería",
            curriculumName = "Pensum",
            periodName = "2026-I",
            totalWeeks = 13,
            currentWeek = 1,
        )

        // Next day is Monday 1970-01-05 -> should advance to week 2
        clock.millis = 4L * 86_400_000L + 9L * 3_600_000L
        val mondayPeriod = onboarding.loadActivePeriod(userId)
        assertEquals(2, mondayPeriod?.currentWeek)
        assertEquals(2, store.activePeriod.value?.currentWeek)

        // Same week Friday 1970-01-09 -> stays week 2
        clock.millis = 8L * 86_400_000L + 9L * 3_600_000L
        assertEquals(2, onboarding.loadActivePeriod(userId)?.currentWeek)

        // 20 weeks later -> clamped to totalWeeks (13)
        clock.millis = (4L + 140L) * 86_400_000L
        assertEquals(13, onboarding.loadActivePeriod(userId)?.currentWeek)

        // Manual edit updates name, totalWeeks, and currentWeek immediately
        val edited = onboarding.updateActivePeriod(
            userId = userId,
            periodName = "2026-II",
            totalWeeks = 16,
            currentWeek = 5,
        )
        assertEquals("2026-II", edited?.name)
        assertEquals(16, edited?.totalWeeks)
        assertEquals(5, edited?.currentWeek)
        assertEquals(5, store.activePeriod.value?.currentWeek)

        driver.close()
    }
}
