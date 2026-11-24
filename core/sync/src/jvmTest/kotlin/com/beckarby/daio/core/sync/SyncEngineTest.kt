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

    @Test
    fun offlineSubjectWithTeacherAndScheduleSyncsWhenOnline() = runBlocking {
        val driver = createInMemoryDriver()
        val database = createDaioDatabase(driver)
        val teacherGateway = InMemoryTeacherSyncGateway()
        val academicGateway = InMemoryAcademicSyncGateway()
        val connectivity = MutableConnectivityMonitor(initialOnline = false)
        val clock = FakeClock(5_000L)
        val engine = SyncEngine(database, teacherGateway, connectivity, clock, academicGateway)

        val userId = "user-1"
        database.teacherQueries.upsertLocal(
            id = "teacher-1",
            user_id = userId,
            name = "Dra. Elena Ríos",
            email = "elena.rios@uni.edu",
            updated_at = 5_000L,
        )
        database.subjectQueries.upsertSubjectLocal(
            id = "subj-1",
            user_id = userId,
            period_id = "period-1",
            teacher_id = "teacher-1",
            name = "Sistemas Distribuidos",
            code = "INF-312",
            credits = 3L,
            classroom = "Lab B-105",
            grading_scale = "Scale20",
            passing_grade = 10.0,
            link_to_curriculum = 1L,
            updated_at = 5_000L,
        )
        database.subjectQueries.upsertScheduleBlockLocal(
            id = "block-1",
            user_id = userId,
            subject_id = "subj-1",
            days_csv = "LUN,MIÉ",
            start_time = "08:00",
            end_time = "10:00",
            block_type = "Theory",
            classroom = "Lab B-105",
            position = 0L,
            updated_at = 5_000L,
        )

        engine.syncNow(userId)
        assertEquals(SyncStatus.Pending(3), engine.status.value)

        connectivity.setOnline(true)
        clock.currentMillis = 6_000L
        engine.syncNow(userId)

        assertEquals(SyncStatus.Synced, engine.status.value)
        assertEquals(1, teacherGateway.snapshotForUser(userId).size)
        assertEquals(1, academicGateway.subjectsForUser(userId).size)
        assertEquals(1, academicGateway.blocksForUser(userId).size)
        assertEquals("Sistemas Distribuidos", academicGateway.subjectsForUser(userId).first().name)
        driver.close()
    }
}
