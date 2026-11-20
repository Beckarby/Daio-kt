package com.beckarby.daio.core.database

import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.UuidIdGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class OnboardingLocalStoreTest {
    private class FixedClock(private val millis: Long) : DaioClock {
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
            clock = FixedClock(10_000L),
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
}
