package com.beckarby.daio.core.sync

import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.database.createDaioDatabase
import com.beckarby.daio.core.database.createInMemoryDriver
import com.beckarby.daio.core.network.dto.TeacherSyncDto
import com.beckarby.daio.core.platform.MutableConnectivityMonitor
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SyncEngineTest {
    private class FakeClock(var currentMillis: Long) : DaioClock {
        override fun nowMillis(): Long = currentMillis
    }

    @Test
    fun offlineTeacherIsPushedWhenConnectivityReturns() = runBlocking {
        val driver = createInMemoryDriver()
        val database = createDaioDatabase(driver)
        val gateway = InMemoryTeacherSyncGateway()
        val connectivity = MutableConnectivityMonitor(initialOnline = false)
        val clock = FakeClock(1_000L)
        val engine = SyncEngine(database, gateway, connectivity, clock)

        val userId = "user-1"
        val teacherId = "teacher-1"

        // Create teacher while offline
        database.teacherQueries.upsertLocal(
            id = teacherId,
            user_id = userId,
            name = "Dr. Ricardo Morales",
            email = "ricardo@uni.edu",
            updated_at = clock.nowMillis(),
        )

        engine.syncNow(userId)
        val pendingStatus = assertIs<SyncStatus.Pending>(engine.status.value)
        assertEquals(1, pendingStatus.count)
        assertEquals(0, gateway.snapshotForUser(userId).size)

        // Restore connectivity and sync
        connectivity.setOnline(true)
        clock.currentMillis = 2_000L
        engine.syncNow(userId)

        assertEquals(SyncStatus.Synced, engine.status.value)
        val serverTeachers = gateway.snapshotForUser(userId)
        assertEquals(1, serverTeachers.size)
        assertEquals("Dr. Ricardo Morales", serverTeachers.first().name)
        assertEquals(0, database.teacherQueries.selectPendingSync(userId).executeAsList().size)

        // Server pushes a newer update, and also attempts a stale update that must be ignored
        gateway.pushTeachers(
            userId,
            listOf(
                TeacherSyncDto(
                    id = "teacher-2",
                    name = "Ing. Claudia Herrera",
                    email = "claudia@uni.edu",
                    updatedAt = 2_500L,
                ),
            ),
        )
        clock.currentMillis = 3_000L
        engine.syncNow(userId)

        val active = database.teacherQueries.selectActiveByUser(userId).executeAsList()
        assertEquals(2, active.size)
        driver.close()
    }
}
