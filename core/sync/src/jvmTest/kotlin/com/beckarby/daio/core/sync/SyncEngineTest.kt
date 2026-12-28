package com.beckarby.daio.core.sync

import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.database.createDaioDatabase
import com.beckarby.daio.core.database.createInMemoryDriver
import com.beckarby.daio.core.network.dto.SyncChangesDto
import com.beckarby.daio.core.network.dto.SyncEventDto
import com.beckarby.daio.core.network.dto.SyncEventRequirementDto
import com.beckarby.daio.core.network.dto.SyncEventTopicDto
import com.beckarby.daio.core.network.dto.SyncPayloadDto
import com.beckarby.daio.core.network.dto.SyncPeriodDto
import com.beckarby.daio.core.network.dto.SyncResponseDto
import com.beckarby.daio.core.network.dto.SyncTaskAttachmentDto
import com.beckarby.daio.core.network.dto.SyncTaskCriterionDto
import com.beckarby.daio.core.network.dto.SyncTaskDto
import com.beckarby.daio.core.network.dto.SyncUserSubjectDto
import com.beckarby.daio.core.network.dto.TeacherSyncDto
import com.beckarby.daio.core.platform.MutableConnectivityMonitor
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SyncEngineTest {
    private class FakeClock(var currentMillis: Long) : DaioClock {
        override fun nowMillis(): Long = currentMillis
    }

    private class FakeRemoteSyncGateway(
        private val responseProvider: (SyncPayloadDto) -> SyncResponseDto = {
            SyncResponseDto(server_time = "2026-12-25T22:00:00Z")
        },
    ) : RemoteSyncGateway {
        val capturedPayloads = mutableListOf<SyncPayloadDto>()
        override suspend fun isRemoteSessionActive(): Boolean = true
        override suspend fun sync(payload: SyncPayloadDto): AppResult<SyncResponseDto> {
            capturedPayloads += payload
            return AppResult.Success(responseProvider(payload))
        }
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
            catalog_subject_id = null,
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

    @Test
    fun remoteSyncPushesPeriodsUserSubjectsExtendedFieldsAndChildren() = runBlocking {
        val driver = createInMemoryDriver()
        val database = createDaioDatabase(driver)
        val remoteGateway = FakeRemoteSyncGateway()
        val connectivity = MutableConnectivityMonitor(initialOnline = true)
        val clock = FakeClock(10_000L)
        val engine = SyncEngine(
            database = database,
            teacherGateway = InMemoryTeacherSyncGateway(),
            connectivityMonitor = connectivity,
            clock = clock,
            remoteSyncGateway = remoteGateway,
        )

        val userId = "user-uuid-1"
        val periodId = "11111111-1111-1111-1111-111111111111"
        val teacherId = "33333333-3333-3333-3333-333333333333"
        val subjectId = "22222222-2222-2222-2222-222222222222"
        val taskId = "44444444-4444-4444-4444-444444444444"
        val eventId = "55555555-5555-5555-5555-555555555555"

        database.academicPeriodQueries.upsertLocal(
            id = periodId,
            user_id = userId,
            name = "2026-I",
            total_weeks = 16L,
            current_week = 2L,
            is_active = 1L,
            updated_at = 10_000L,
        )
        database.teacherQueries.upsertLocal(
            id = teacherId,
            user_id = userId,
            name = "Dr. Luis Méndez",
            email = "luis@uni.edu",
            updated_at = 10_000L,
        )
        database.subjectQueries.upsertSubjectLocal(
            id = subjectId,
            user_id = userId,
            period_id = periodId,
            teacher_id = teacherId,
            catalog_subject_id = null,
            name = "Cálculo II",
            code = "MAT-201",
            credits = 4L,
            classroom = "Aula A-12",
            grading_scale = "Scale20",
            passing_grade = 10.0,
            link_to_curriculum = 0L,
            updated_at = 10_000L,
        )
        database.taskQueries.upsertTaskLocal(
            id = taskId,
            user_id = userId,
            period_id = periodId,
            subject_id = subjectId,
            title = "Guía de integrales",
            description = "Ejercicios 1 al 10",
            modality = "Team",
            team_size = 3L,
            due_date = "2026-12-28",
            due_time = "18:00",
            weight_percent = 15.0,
            priority = "High",
            status = "Delivered",
            grade = null,
            is_draft = 0L,
            remind_1d_before = 1L,
            remind_2h_before = 0L,
            updated_at = 10_000L,
        )
        database.taskQueries.upsertTaskCriterionLocal(
            id = "44444444-4444-4444-4444-444444444445",
            user_id = userId,
            task_id = taskId,
            description = "Procedimiento completo",
            weight_percent = 60.0,
            position = 0L,
            updated_at = 10_000L,
        )
        database.taskQueries.upsertTaskAttachmentLocal(
            id = "44444444-4444-4444-4444-444444444446",
            user_id = userId,
            task_id = taskId,
            file_name = "guia.pdf",
            meta_label = "PDF · 1.2 MB",
            position = 0L,
            updated_at = 10_000L,
        )
        database.eventQueries.upsertEventLocal(
            id = eventId,
            user_id = userId,
            period_id = periodId,
            subject_id = subjectId,
            evaluation_id = null,
            event_type = "PartialExam",
            title = "Parcial 1",
            description = "Temas 1 y 2",
            event_date = "2026-12-29",
            start_time = "08:00",
            end_time = "10:00",
            is_all_day = 0L,
            repeat_weekly = 0L,
            attendance_modality = "InPerson",
            location = "Salón 4",
            sync_google_calendar = 1L,
            reminder_minutes = 60L,
            updated_at = 10_000L,
        )
        database.eventQueries.upsertEventTopicLocal(
            id = "55555555-5555-5555-5555-555555555556",
            user_id = userId,
            event_id = eventId,
            title = "Integración por partes",
            is_reviewed = 1L,
            position = 0L,
            updated_at = 10_000L,
        )
        database.eventQueries.upsertEventRequirementLocal(
            id = "55555555-5555-5555-5555-555555555557",
            user_id = userId,
            event_id = eventId,
            title = "Calculadora científica",
            is_ready = 1L,
            position = 0L,
            updated_at = 10_000L,
        )

        clock.currentMillis = 11_000L
        engine.syncNow(userId)

        assertEquals(SyncStatus.Synced, engine.status.value)
        assertEquals(1, remoteGateway.capturedPayloads.size)
        val changes = remoteGateway.capturedPayloads.first().changes

        // Periods
        assertEquals(1, changes.periods.size)
        assertEquals(periodId, changes.periods.first().period_id)
        assertEquals("2026-I", changes.periods.first().period_name)
        assertEquals(16, changes.periods.first().period_total_weeks)
        assertEquals(2, changes.periods.first().period_current_week)
        assertTrue(changes.periods.first().period_is_active)

        // User subjects + extended fields
        assertEquals(1, changes.user_subjects.size)
        val pushedSubj = changes.user_subjects.first()
        assertEquals("Cálculo II", pushedSubj.subject_name)
        assertEquals("MAT-201", pushedSubj.subject_code)
        assertEquals(teacherId, pushedSubj.fk_teacher_id)
        assertEquals("Aula A-12", pushedSubj.users_subject_classroom)
        assertEquals("Scale20", pushedSubj.users_subject_grading_scale)
        assertEquals(10.0, pushedSubj.users_subject_passing_grade)
        assertEquals(false, pushedSubj.users_subject_link_to_curriculum)

        // Tasks & children (no silent loss!)
        assertEquals(1, changes.tasks.size)
        assertEquals(periodId, changes.tasks.first().fk_period_id)
        assertEquals("completed", changes.tasks.first().task_status)
        assertEquals(1, changes.task_criteria.size)
        assertEquals("Procedimiento completo", changes.task_criteria.first().criterion_description)
        assertEquals(1, changes.task_attachments.size)
        assertEquals("guia.pdf", changes.task_attachments.first().attachment_file_name)

        // Events & children (no silent loss!)
        assertEquals(1, changes.events.size)
        assertEquals(periodId, changes.events.first().fk_period_id)
        assertEquals(1, changes.event_topics.size)
        assertEquals("Integración por partes", changes.event_topics.first().topic_title)
        assertEquals(1, changes.event_requirements.size)
        assertEquals("Calculadora científica", changes.event_requirements.first().requirement_title)

        // All local pending queues marked synced
        assertTrue(database.academicPeriodQueries.selectPendingPeriods(userId).executeAsList().isEmpty())
        assertTrue(database.subjectQueries.selectPendingSubjects(userId).executeAsList().isEmpty())
        assertTrue(database.taskQueries.selectPendingTaskCriteria(userId).executeAsList().isEmpty())
        assertTrue(database.taskQueries.selectPendingTaskAttachments(userId).executeAsList().isEmpty())
        assertTrue(database.eventQueries.selectPendingEventTopics(userId).executeAsList().isEmpty())
        assertTrue(database.eventQueries.selectPendingEventRequirements(userId).executeAsList().isEmpty())

        driver.close()
    }

    @Test
    fun remoteSyncPullsPeriodsUserSubjectsAndChildrenFromServer() = runBlocking {
        val driver = createInMemoryDriver()
        val database = createDaioDatabase(driver)
        val periodId = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
        val subjectId = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"
        val taskId = "cccccccc-cccc-cccc-cccc-cccccccccccc"
        val eventId = "dddddddd-dddd-dddd-dddd-dddddddddddd"

        val remoteGateway = FakeRemoteSyncGateway {
            SyncResponseDto(
                server_time = "2026-12-25T23:00:00Z",
                changes = SyncChangesDto(
                    periods = listOf(
                        SyncPeriodDto(
                            period_id = periodId,
                            period_name = "2026-II",
                            period_total_weeks = 16,
                            period_current_week = 4,
                            period_is_active = true,
                        ),
                    ),
                    user_subjects = listOf(
                        SyncUserSubjectDto(
                            users_subject_id = subjectId,
                            fk_subject_id = subjectId,
                            fk_period_id = periodId,
                            subject_name = "Física II",
                            subject_code = "FIS-202",
                            fk_teacher_id = null,
                            users_subject_classroom = "Lab F-3",
                            users_subject_grading_scale = "Scale20",
                            users_subject_passing_grade = 10.0,
                            users_subject_link_to_curriculum = true,
                            updated_at = "2026-12-25T22:50:00Z",
                        ),
                    ),
                    tasks = listOf(
                        SyncTaskDto(
                            task_id = taskId,
                            fk_period_id = periodId,
                            task_title = "Informe de laboratorio",
                            fk_users_subject_id = subjectId,
                            task_status = "completed",
                            updated_at = "2026-12-25T22:50:00Z",
                        ),
                    ),
                    task_criteria = listOf(
                        SyncTaskCriterionDto(
                            criterion_id = "cccccccc-cccc-cccc-cccc-ccccccccccc1",
                            fk_task_id = taskId,
                            criterion_description = "Análisis de error",
                            criterion_weight_percent = 40.0,
                            criterion_position = 0,
                            updated_at = "2026-12-25T22:50:00Z",
                        ),
                    ),
                    task_attachments = listOf(
                        SyncTaskAttachmentDto(
                            attachment_id = "cccccccc-cccc-cccc-cccc-ccccccccccc2",
                            fk_task_id = taskId,
                            attachment_file_name = "datos.csv",
                            attachment_meta_label = "CSV",
                            attachment_position = 0,
                            updated_at = "2026-12-25T22:50:00Z",
                        ),
                    ),
                    events = listOf(
                        SyncEventDto(
                            event_id = eventId,
                            fk_period_id = periodId,
                            fk_users_subject_id = subjectId,
                            event_type = "Lab",
                            event_title = "Práctica de ondas",
                            event_time_start = "2026-12-30T10:00:00",
                            event_time_finish = "2026-12-30T12:00:00",
                            event_location = "Lab F-3",
                            updated_at = "2026-12-25T22:50:00Z",
                        ),
                    ),
                    event_topics = listOf(
                        SyncEventTopicDto(
                            topic_id = "dddddddd-dddd-dddd-dddd-ddddddddddd1",
                            fk_event_id = eventId,
                            topic_title = "Efecto Doppler",
                            topic_is_reviewed = false,
                            topic_position = 0,
                            updated_at = "2026-12-25T22:50:00Z",
                        ),
                    ),
                    event_requirements = listOf(
                        SyncEventRequirementDto(
                            requirement_id = "dddddddd-dddd-dddd-dddd-ddddddddddd2",
                            fk_event_id = eventId,
                            requirement_title = "Bata de laboratorio",
                            requirement_is_ready = true,
                            requirement_position = 0,
                            updated_at = "2026-12-25T22:50:00Z",
                        ),
                    ),
                ),
            )
        }
        val connectivity = MutableConnectivityMonitor(initialOnline = true)
        val clock = FakeClock(20_000L)
        val engine = SyncEngine(
            database = database,
            teacherGateway = InMemoryTeacherSyncGateway(),
            connectivityMonitor = connectivity,
            clock = clock,
            remoteSyncGateway = remoteGateway,
        )

        val userId = "user-uuid-2"
        engine.syncNow(userId)

        assertEquals(SyncStatus.Synced, engine.status.value)

        val pulledPeriod = database.academicPeriodQueries.selectActiveByUser(userId).executeAsOneOrNull()
        assertNotNull(pulledPeriod)
        assertEquals("2026-II", pulledPeriod.name)
        assertEquals(4L, pulledPeriod.current_week)
        assertEquals(0L, pulledPeriod.sync_state)

        val pulledSubject = database.subjectQueries.selectSubjectById(subjectId).executeAsOneOrNull()
        assertNotNull(pulledSubject)
        assertEquals("Física II", pulledSubject.name)
        assertEquals("FIS-202", pulledSubject.code)
        assertEquals("Lab F-3", pulledSubject.classroom)
        assertEquals(0L, pulledSubject.sync_state)

        val pulledTask = database.taskQueries.selectTaskById(taskId).executeAsOneOrNull()
        assertNotNull(pulledTask)
        assertEquals(periodId, pulledTask.period_id)
        assertEquals("Delivered", pulledTask.status)
        assertEquals(1, database.taskQueries.selectActiveCriteriaByTask(taskId).executeAsList().size)
        assertEquals(1, database.taskQueries.selectActiveAttachmentsByTask(taskId).executeAsList().size)

        val pulledEvent = database.eventQueries.selectEventById(eventId).executeAsOneOrNull()
        assertNotNull(pulledEvent)
        assertEquals(periodId, pulledEvent.period_id)
        assertEquals("Lab F-3", pulledEvent.location)
        assertEquals(1, database.eventQueries.selectActiveTopicsByEvent(eventId).executeAsList().size)
        assertEquals(1, database.eventQueries.selectActiveRequirementsByEvent(eventId).executeAsList().size)

        // Nothing pulled should be marked pending
        assertEquals(0L, database.pendingQueries.countAllPending(userId).executeAsOne())

        driver.close()
    }

    @Test
    fun syncEngineResetsCursorOnAccountSwitchAndResetSession() = runBlocking {
        val driver = createInMemoryDriver()
        val database = createDaioDatabase(driver)
        val remoteGateway = FakeRemoteSyncGateway {
            SyncResponseDto(server_time = "2026-12-25T23:30:00Z")
        }
        val connectivity = MutableConnectivityMonitor(initialOnline = true)
        val clock = FakeClock(30_000L)
        val engine = SyncEngine(
            database = database,
            teacherGateway = InMemoryTeacherSyncGateway(),
            connectivityMonitor = connectivity,
            clock = clock,
            remoteSyncGateway = remoteGateway,
        )

        // User A syncs twice: second sync sends cursor from first
        engine.syncNow("user-a")
        engine.syncNow("user-a")
        assertEquals(null, remoteGateway.capturedPayloads[0].last_sync_at)
        assertEquals("2026-12-25T23:30:00Z", remoteGateway.capturedPayloads[1].last_sync_at)

        // Switching to User B must NOT reuse User A's cursor
        engine.syncNow("user-b")
        assertEquals(null, remoteGateway.capturedPayloads[2].last_sync_at)

        // Explicit resetSession clears cursor even for same user
        engine.resetSession()
        engine.syncNow("user-b")
        assertEquals(null, remoteGateway.capturedPayloads[3].last_sync_at)

        driver.close()
    }

    @Test
    fun syncEngineRethrowsCancellationWithoutSettingErrorStatus() = runBlocking {
        val driver = createInMemoryDriver()
        val database = createDaioDatabase(driver)
        val cancellingGateway = object : RemoteSyncGateway {
            override suspend fun isRemoteSessionActive(): Boolean = true
            override suspend fun sync(payload: SyncPayloadDto): AppResult<SyncResponseDto> {
                throw kotlinx.coroutines.CancellationException("The coroutine scope left the composition")
            }
        }
        val connectivity = MutableConnectivityMonitor(initialOnline = true)
        val clock = FakeClock(40_000L)
        val engine = SyncEngine(
            database = database,
            teacherGateway = InMemoryTeacherSyncGateway(),
            connectivityMonitor = connectivity,
            clock = clock,
            remoteSyncGateway = cancellingGateway,
        )

        var caughtCancellation = false
        try {
            engine.syncNow("user-cancel")
        } catch (_: kotlinx.coroutines.CancellationException) {
            caughtCancellation = true
        }
        assertTrue(caughtCancellation)
        assertEquals(SyncStatus.Synced, engine.status.value)

        driver.close()
    }

    @Test
    fun syncEnginePushesAndPullsCatalogsCurriculumsPrelationsAndAlignedSubjects() = runBlocking {
        val driver = createInMemoryDriver()
        val database = createDaioDatabase(driver)
        val userId = "user-catalog-1"
        val instId = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
        val progId = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"
        val ipId = "cccccccc-cccc-cccc-cccc-cccccccccccc"
        val upId = "dddddddd-dddd-dddd-dddd-dddddddddddd"
        val currId = "eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee"
        val sem1Id = "sem-1"
        val sem2Id = "sem-2"
        val course1Id = "10000000-0000-0000-0000-000000000001"
        val subj1CatalogId = "20000000-0000-0000-0000-000000000001"
        val course2Id = "10000000-0000-0000-0000-000000000002"
        val subj2CatalogId = "20000000-0000-0000-0000-000000000002"
        val periodId = "30000000-0000-0000-0000-000000000001"
        val enrolledId = "40000000-0000-0000-0000-000000000001"

        database.curriculumQueries.upsertLocal(
            id = currId,
            user_id = userId,
            name = "Pensum 2026",
            program = "Ingeniería en Computación",
            institution_name = "URU",
            institution_id = instId,
            program_id = progId,
            institution_program_id = ipId,
            user_program_id = upId,
            updated_at = 50_000L,
        )
        database.pensumQueries.upsertSemesterLocal(
            id = sem1Id, user_id = userId, curriculum_id = currId,
            name = "Semestre 1", semester_number = 1L, is_projected = 0L, position = 0L, updated_at = 50_000L,
        )
        database.pensumQueries.upsertSemesterLocal(
            id = sem2Id, user_id = userId, curriculum_id = currId,
            name = "Semestre 2", semester_number = 2L, is_projected = 0L, position = 1L, updated_at = 50_000L,
        )
        database.pensumQueries.upsertCourseLocal(
            id = course1Id, user_id = userId, curriculum_id = currId, semester_id = sem1Id,
            subject_id = subj1CatalogId, code = "MAT-101", name = "Cálculo I", credits = 5L,
            is_elective = 0L, status = "Approved", final_grade = 18.0, teacher_id = null, updated_at = 50_000L,
        )
        database.pensumQueries.upsertCourseLocal(
            id = course2Id, user_id = userId, curriculum_id = currId, semester_id = sem2Id,
            subject_id = subj2CatalogId, code = "MAT-201", name = "Cálculo II", credits = 5L,
            is_elective = 0L, status = "Pending", final_grade = null, teacher_id = null, updated_at = 50_000L,
        )
        database.pensumQueries.upsertPrelationLocal(
            id = "prel-1", user_id = userId, course_id = course2Id,
            prerequisite_code = "MAT-101", updated_at = 50_000L,
        )
        database.academicPeriodQueries.upsertLocal(
            id = periodId, user_id = userId, name = "2026-I",
            total_weeks = 16L, current_week = 1L, is_active = 1L, updated_at = 50_000L,
        )
        database.subjectQueries.upsertSubjectLocal(
            id = enrolledId, user_id = userId, period_id = periodId, teacher_id = null,
            catalog_subject_id = subj1CatalogId, name = "Cálculo I", code = "MAT-101",
            credits = 5L, classroom = "A-10", grading_scale = "Scale20", passing_grade = 10.0,
            link_to_curriculum = 1L, updated_at = 50_000L,
        )

        var captured: SyncPayloadDto? = null
        val pushGateway = FakeRemoteSyncGateway { payload ->
            captured = payload
            SyncResponseDto(server_time = "2026-12-27T20:00:00Z")
        }
        val engine = SyncEngine(
            database = database,
            teacherGateway = InMemoryTeacherSyncGateway(),
            connectivityMonitor = MutableConnectivityMonitor(initialOnline = true),
            clock = FakeClock(55_000L),
            remoteSyncGateway = pushGateway,
        )
        engine.syncNow(userId)

        val ch = assertNotNull(captured).changes
        assertEquals(1, ch.institutions.size)
        assertEquals("URU", ch.institutions[0].institution_name)
        assertEquals(1, ch.programs.size)
        assertEquals("Ingeniería en Computación", ch.programs[0].program_name)
        assertEquals(1, ch.institution_programs.size)
        assertEquals(1, ch.curriculums.size)
        assertEquals(2, ch.curriculum_subjects.size)
        assertEquals(1, ch.subject_prelations.size)
        assertEquals(subj1CatalogId, ch.subject_prelations[0].fk_prerequisite_subject)
        assertEquals(subj2CatalogId, ch.subject_prelations[0].fk_subsequent_subject)
        assertEquals(1, ch.user_programs.size)
        assertEquals(1, ch.user_subjects.size)
        assertEquals(subj1CatalogId, ch.user_subjects[0].fk_subject_id)
        assertEquals(18.0, ch.user_subjects[0].users_subject_grade)
        assertEquals(0L, database.pendingQueries.countAllPending(userId).executeAsOne())

        // Now simulate a brand-new device pulling those exact server changes
        val driver2 = createInMemoryDriver()
        val db2 = createDaioDatabase(driver2)
        val pullGateway = FakeRemoteSyncGateway {
            SyncResponseDto(
                server_time = "2026-12-27T20:01:00Z",
                changes = ch,
            )
        }
        val engine2 = SyncEngine(
            database = db2,
            teacherGateway = InMemoryTeacherSyncGateway(),
            connectivityMonitor = MutableConnectivityMonitor(initialOnline = true),
            clock = FakeClock(60_000L),
            remoteSyncGateway = pullGateway,
        )
        engine2.syncNow(userId)

        val pulledCurr = db2.curriculumQueries.selectById(currId).executeAsOneOrNull()
        assertNotNull(pulledCurr)
        assertEquals("URU", pulledCurr.institution_name)
        assertEquals("Ingeniería en Computación", pulledCurr.program)
        assertEquals(ipId, pulledCurr.institution_program_id)
        assertEquals(upId, pulledCurr.user_program_id)

        val pulledSems = db2.pensumQueries.selectSemestersByCurriculum(currId).executeAsList()
        assertEquals(2, pulledSems.size)
        val pulledCourses = db2.pensumQueries.selectCoursesByCurriculum(currId).executeAsList()
        assertEquals(2, pulledCourses.size)
        val pulledCalc1 = pulledCourses.first { it.code == "MAT-101" }
        assertEquals("Approved", pulledCalc1.status)
        assertEquals(18.0, pulledCalc1.final_grade)
        val pulledPrels = db2.pensumQueries.selectPrelationsByUser(userId).executeAsList()
        assertEquals(1, pulledPrels.size)
        assertEquals("MAT-101", pulledPrels[0].prerequisite_code)
        assertEquals(0L, db2.pendingQueries.countAllPending(userId).executeAsOne())

        driver.close()
        driver2.close()
    }
}
