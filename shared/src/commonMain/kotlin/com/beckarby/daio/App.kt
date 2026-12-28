package com.beckarby.daio

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioBrandLogo
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.beckarby.daio.core.common.ActivePeriod
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.SystemDaioClock
import com.beckarby.daio.core.common.UuidIdGenerator
import com.beckarby.daio.core.database.DatabaseDriverFactory
import com.beckarby.daio.core.database.OnboardingLocalStore
import com.beckarby.daio.core.database.createDaioDatabase
import com.beckarby.daio.core.designsystem.components.DaioSnackbarHost
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.core.designsystem.theme.DaioThemeId
import com.beckarby.daio.core.designsystem.theme.DaioThemeMode
import com.beckarby.daio.core.designsystem.theme.daioTabTransitionSpec
import com.beckarby.daio.core.network.SessionExpiryBus
import com.beckarby.daio.core.network.createDaioApiClient
import com.beckarby.daio.core.platform.NotificationPermissionStatus
import com.beckarby.daio.core.platform.ReminderScheduler
import com.beckarby.daio.core.platform.createPersistentSecureStorage
import com.beckarby.daio.core.platform.createPlatformConnectivityMonitor
import com.beckarby.daio.core.platform.createPlatformNotifier
import com.beckarby.daio.core.platform.localUtcOffsetMillis
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import com.beckarby.daio.core.sync.HttpRemoteSyncGateway
import com.beckarby.daio.core.sync.InMemoryAcademicSyncGateway
import com.beckarby.daio.core.sync.InMemoryEventSyncGateway
import com.beckarby.daio.core.sync.InMemoryPlanningSyncGateway
import com.beckarby.daio.core.sync.InMemoryTeacherSyncGateway
import com.beckarby.daio.core.sync.SyncEngine
import com.beckarby.daio.core.sync.SyncStatus
import com.beckarby.daio.feature.academic.data.SqlAcademicRepository
import com.beckarby.daio.feature.academic.data.SqlAcademicSummaryRepository
import com.beckarby.daio.feature.academic.data.SqlDocumentRepository
import com.beckarby.daio.feature.academic.data.SqlPensumRepository
import com.beckarby.daio.feature.auth.data.RemoteAuthRepository
import com.beckarby.daio.feature.planning.data.SqlCalendarRepository
import com.beckarby.daio.feature.planning.data.SqlIntegrationsRepository
import com.beckarby.daio.feature.planning.data.SqlPlanningRepository
import com.beckarby.daio.feature.settings.data.SqlSettingsRepository
import com.beckarby.daio.feature.settings.domain.model.UserPreferences
import com.beckarby.daio.feature.settings.domain.model.UserProfile
import kotlinx.coroutines.flow.first
import com.beckarby.daio.feature.auth.navigation.AuthDestination
import com.beckarby.daio.feature.auth.navigation.AuthFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

@Composable
@Preview
fun App() {
    val database by produceState<com.beckarby.daio.core.database.DaioDatabase?>(null) {
        value = withContext(Dispatchers.Default) { createDaioDatabase(DatabaseDriverFactory().createDriver()) }
    }
    val db = database
    if (db == null) {
        val bgColor = if (isSystemInDarkTheme()) Color(0xFF0E0F0F) else Color(0xFFFAF9F7)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor),
            contentAlignment = Alignment.Center,
        ) {
            DaioBrandLogo(size = 80.dp, contentDescription = "Daio")
        }
    } else {
        AppContent(db)
    }
}

@Composable
private fun AppContent(database: com.beckarby.daio.core.database.DaioDatabase) {
    var activeUserId by remember { mutableStateOf("local-user") }
    val secureStorage = remember { createPersistentSecureStorage() }
    val sessionExpiryBus = remember { SessionExpiryBus() }
    val apiClient = remember { createDaioApiClient(secureStorage, sessionExpiryBus) }
    val authRepository = remember { RemoteAuthRepository(apiClient, secureStorage) }
    val connectivityMonitor = remember { createPlatformConnectivityMonitor() }
    val notifier = remember { createPlatformNotifier() }
    val clock = remember { SystemDaioClock() }
    val idGenerator = remember { UuidIdGenerator() }
    val activePeriodStore = remember { ActivePeriodStore() }
    val onboardingStore = remember {
        OnboardingLocalStore(
            database = database,
            activePeriodStore = activePeriodStore,
            idGenerator = idGenerator,
            clock = clock,
            localOffsetMillisProvider = ::localUtcOffsetMillis,
        )
    }
    val syncEngine = remember {
        SyncEngine(
            database = database,
            teacherGateway = InMemoryTeacherSyncGateway(),
            connectivityMonitor = connectivityMonitor,
            clock = clock,
            academicGateway = InMemoryAcademicSyncGateway(),
            planningGateway = InMemoryPlanningSyncGateway(),
            eventGateway = InMemoryEventSyncGateway(),
            remoteSyncGateway = HttpRemoteSyncGateway(
                apiClient = apiClient,
                secureStorage = secureStorage,
            ),
        )
    }
    val academicRepository = remember {
        SqlAcademicRepository(
            database = database,
            idGenerator = idGenerator,
            clock = clock,
            syncEngine = syncEngine,
            notifier = notifier,
        )
    }
    val summaryRepository = remember {
        SqlAcademicSummaryRepository(
            database = database,
            academicRepository = academicRepository,
            clock = clock,
            syncEngine = syncEngine,
        )
    }
    val pensumRepository = remember {
        SqlPensumRepository(
            database = database,
            idGenerator = idGenerator,
            clock = clock,
            syncEngine = syncEngine,
        )
    }
    val documentRepository = remember {
        SqlDocumentRepository(
            database = database,
            idGenerator = idGenerator,
            clock = clock,
            syncEngine = syncEngine,
            apiClient = apiClient,
        )
    }
    val planningRepository = remember {
        SqlPlanningRepository(
            database = database,
            idGenerator = idGenerator,
            clock = clock,
            syncEngine = syncEngine,
            notifier = notifier,
        )
    }
    val calendarRepository = remember {
        SqlCalendarRepository(
            database = database,
            idGenerator = idGenerator,
            clock = clock,
            syncEngine = syncEngine,
            notifier = notifier,
        )
    }
    val integrationsRepository = remember {
        SqlIntegrationsRepository(
            database = database,
            idGenerator = idGenerator,
            clock = clock,
            notifier = notifier,
            syncEngine = syncEngine,
            apiClient = apiClient,
        )
    }
    val settingsRepository = remember {
        SqlSettingsRepository(
            database = database,
            clock = clock,
            apiClient = apiClient,
        )
    }

    val isAuthenticated by authRepository.isAuthenticated.collectAsState(initial = false)
    val activePeriod by activePeriodStore.activePeriod.collectAsState()
    val syncStatus by syncEngine.status.collectAsState()
    val userPreferences by settingsRepository.observePreferences(activeUserId)
        .collectAsState(initial = UserPreferences())
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var sessionResolved by remember { mutableStateOf(false) }
    var periodLoaded by remember { mutableStateOf(false) }
    var authInitialDestination by remember { mutableStateOf(AuthDestination.Welcome) }
    var authSessionKey by remember { mutableStateOf(0) }
    var manualRefreshing by remember { mutableStateOf(false) }

    fun resetClientSession(nextAuthDestination: AuthDestination = AuthDestination.Welcome) {
        authInitialDestination = nextAuthDestination
        authSessionKey += 1
        activePeriodStore.set(null)
        syncEngine.resetSession()
        periodLoaded = false
        activeUserId = "local-user"
    }

    LaunchedEffect(Unit) {
        val initialToken = secureStorage.getToken()
        if (initialToken == "daio-offline-session") {
            val period = withContext(Dispatchers.Default) {
                onboardingStore.loadActivePeriod("local-user")
            }
            if (period == null) {
                authRepository.logout()
            }
        }
        sessionResolved = true
    }

    LaunchedEffect(isAuthenticated, sessionResolved) {
        if (!sessionResolved) return@LaunchedEffect
        if (!isAuthenticated) {
            periodLoaded = false
            return@LaunchedEffect
        }

        periodLoaded = false
        val token = secureStorage.getToken()
        val isLocalOnly = token == null ||
            token == "daio-offline-session" ||
            token.startsWith("daio-token-")

        val resolvedUserId = if (isLocalOnly) {
            "local-user"
        } else {
            secureStorage.getUserId()?.takeIf { it.isNotBlank() && it != "local-user" }
                ?: when (val me = apiClient.getCurrentUser()) {
                    is AppResult.Success -> me.value.users_id.ifBlank { "local-user" }.also { id ->
                        if (id != "local-user") secureStorage.saveUserId(id)
                    }
                    is AppResult.Failure -> "local-user"
                }
        }

        activeUserId = resolvedUserId
        val initialPeriod = withContext(Dispatchers.Default) {
            onboardingStore.loadActivePeriod(resolvedUserId)
        }

        if (resolvedUserId != "local-user" && connectivityMonitor.isOnline.value) {
            if (initialPeriod != null) {
                // Warm start with local cache; refresh preferences, integrations, and cloud data in background
                periodLoaded = true
                settingsRepository.syncRemoteSettings(resolvedUserId)
                integrationsRepository.syncRemoteIntegrations(resolvedUserId)
                syncEngine.syncNow(resolvedUserId)
                withContext(Dispatchers.Default) {
                    onboardingStore.loadActivePeriod(resolvedUserId)
                }
            } else {
                // Fresh install / cleared data / post-logout: pull settings & cloud data BEFORE deciding FirstUse
                settingsRepository.syncRemoteSettings(resolvedUserId)
                integrationsRepository.syncRemoteIntegrations(resolvedUserId)
                syncEngine.syncNow(resolvedUserId)
                val syncedPeriod = withContext(Dispatchers.Default) {
                    onboardingStore.loadActivePeriod(resolvedUserId)
                }
                if (syncedPeriod == null) {
                    val remoteProfile = settingsRepository.observeProfile(resolvedUserId).first()
                    if (remoteProfile.programName.isNotBlank() || remoteProfile.currentSemesterLabel.isNotBlank()) {
                        withContext(Dispatchers.Default) {
                            onboardingStore.completeFirstUse(
                                userId = resolvedUserId,
                                programName = remoteProfile.programName.ifBlank { "Mi carrera" },
                                curriculumName = "Pensum principal",
                                periodName = remoteProfile.currentSemesterLabel.ifBlank { "Período actual" },
                                totalWeeks = 16,
                                currentWeek = 1,
                            )
                            syncEngine.refreshPendingStatus(resolvedUserId)
                        }
                    }
                }
                periodLoaded = true
            }
        } else {
            periodLoaded = true
        }
    }

    // Automatic cloud sync when connectivity transitions back online
    LaunchedEffect(isAuthenticated, activeUserId) {
        if (!isAuthenticated || activeUserId == "local-user") return@LaunchedEffect
        var wasOffline = false
        connectivityMonitor.isOnline.collect { online ->
            if (online) {
                if (wasOffline) {
                    wasOffline = false
                    syncEngine.syncNow(activeUserId)
                    withContext(Dispatchers.Default) {
                        onboardingStore.loadActivePeriod(activeUserId)
                    }
                }
            } else {
                wasOffline = true
                syncEngine.refreshPendingStatus(activeUserId)
            }
        }
    }

    LaunchedEffect(isAuthenticated, activeUserId) {
        if (!isAuthenticated || activeUserId == "local-user") return@LaunchedEffect
        var consecutivePendingRetries = 0
        syncEngine.status.collect { status ->
            when (status) {
                is SyncStatus.Pending -> {
                    while (connectivityMonitor.isOnline.value && syncEngine.status.value is SyncStatus.Pending) {
                        val waitMs = if (consecutivePendingRetries > 0) 15_000L else 1_500L
                        delay(waitMs)
                        if (!connectivityMonitor.isOnline.value || syncEngine.status.value !is SyncStatus.Pending) break
                        consecutivePendingRetries += 1
                        syncEngine.syncNow(activeUserId)
                        if (syncEngine.status.value is SyncStatus.Synced) {
                            consecutivePendingRetries = 0
                            break
                        }
                    }
                }
                SyncStatus.Synced -> {
                    consecutivePendingRetries = 0
                }
                else -> Unit
            }
        }
    }

    LaunchedEffect(isAuthenticated, activeUserId, activePeriod?.id) {
        if (!isAuthenticated || activeUserId == "local-user" || activePeriod == null) return@LaunchedEffect
        while (true) {
            delay(60_000L)
            if (connectivityMonitor.isOnline.value) {
                syncEngine.syncNow(activeUserId)
            }
            withContext(Dispatchers.Default) {
                onboardingStore.loadActivePeriod(activeUserId)
            }
        }
    }

    LaunchedEffect(isAuthenticated, activeUserId, activePeriod?.id, userPreferences.pushNotificationsEnabled) {
        val period = activePeriod ?: return@LaunchedEffect
        if (!isAuthenticated || !userPreferences.pushNotificationsEnabled) return@LaunchedEffect
        if (notifier.permissionStatus.first() != NotificationPermissionStatus.Granted) return@LaunchedEffect
        withContext(Dispatchers.Default) {
            val now = clock.nowMillis()
            database.subjectQueries.selectActiveSubjectsByPeriod(activeUserId, period.id)
                .executeAsList()
                .forEach { subject ->
                    val blocks = database.subjectQueries.selectActiveBlocksBySubject(subject.id)
                        .executeAsList()
                        .map { it.days_csv to it.start_time }
                    if (blocks.isNotEmpty()) {
                        ReminderScheduler.scheduleClassReminders(
                            notifier = notifier,
                            subjectId = subject.id,
                            subjectName = subject.name,
                            classroom = subject.classroom.ifBlank { null },
                            blocks = blocks,
                            nowMillis = now,
                        )
                    }
                }
            database.taskQueries.selectActiveTasksByPeriod(activeUserId, period.id)
                .executeAsList()
                .forEach { task ->
                    val isActive = task.is_draft == 0L &&
                        (task.status == "Pending" || task.status == "InProgress")
                    if (isActive && (task.remind_1d_before != 0L || task.remind_2h_before != 0L)) {
                        ReminderScheduler.scheduleTaskReminders(
                            notifier = notifier,
                            taskId = task.id,
                            title = task.title,
                            dueDate = task.due_date,
                            dueTime = task.due_time,
                            remind1dBefore = task.remind_1d_before != 0L,
                            remind2hBefore = task.remind_2h_before != 0L,
                            isActive = true,
                            nowMillis = now,
                        )
                    }
                }
        }
    }

    LaunchedEffect(authRepository, sessionExpiryBus) {
        merge(authRepository.sessionExpiredEvents, sessionExpiryBus.events).collect {
            resetClientSession(AuthDestination.Login)
            snackbarHostState.showSnackbar("Tu sesión expiró (401). Inicia sesión nuevamente.")
        }
    }

    val systemDark = isSystemInDarkTheme()
    val effectiveDarkTheme = when (userPreferences.themeMode) {
        DaioThemeMode.Light -> false
        DaioThemeMode.Dark -> true
        DaioThemeMode.Auto -> systemDark
    }
    DaioTheme(
        themeId = userPreferences.themeId,
        themeMode = userPreferences.themeMode,
        fontScale = userPreferences.fontScalePreset.scale,
        languageCode = userPreferences.language.code,
    ) {
        val currentPeriod = activePeriod
        val rootState: RootScreenState = when {
            !sessionResolved -> RootScreenState.LoadingPeriod
            !isAuthenticated -> RootScreenState.Auth
            !periodLoaded -> RootScreenState.LoadingPeriod
            currentPeriod == null -> RootScreenState.FirstUse
            else -> RootScreenState.Main(currentPeriod)
        }
        val barsDark = if (rootState is RootScreenState.Auth) false else effectiveDarkTheme
        SystemBarsAppearance(darkTheme = barsDark)

        Scaffold(
            snackbarHost = { DaioSnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { _ ->
            AnimatedContent(
                targetState = rootState,
                transitionSpec = { daioTabTransitionSpec() },
                contentKey = { it::class },
                label = "rootScreen",
            ) { state ->
                when (state) {
                    RootScreenState.Auth -> AuthFlow(
                        repository = authRepository,
                        onAuthenticated = { session ->
                            authInitialDestination = AuthDestination.Welcome
                            val resolvedUserId = session.userId.ifBlank { "local-user" }
                            if (resolvedUserId == "local-user") {
                                scope.launch {
                                    val current = settingsRepository.observeProfile(resolvedUserId).first()
                                    settingsRepository.saveProfile(
                                        userId = resolvedUserId,
                                        profile = current.copy(
                                            fullName = session.fullName.ifBlank { current.fullName },
                                            email = session.email.ifBlank { current.email },
                                        ),
                                    )
                                }
                            }
                        },
                        initialDestination = authInitialDestination,
                        sessionKey = authSessionKey,
                    )

                    RootScreenState.LoadingPeriod -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        DaioBrandLogo(size = 80.dp, contentDescription = "Daio")
                    }

                    RootScreenState.FirstUse -> FirstUseScreen(
                        onComplete = { institution, program, curriculum, period, totalWeeks, currentWeek ->
                            scope.launch {
                                withContext(Dispatchers.Default) {
                                    onboardingStore.completeFirstUse(
                                        userId = activeUserId,
                                        programName = program,
                                        curriculumName = curriculum,
                                        periodName = period,
                                        totalWeeks = totalWeeks,
                                        currentWeek = currentWeek,
                                        institutionName = institution,
                                    )
                                    syncEngine.refreshPendingStatus(activeUserId)
                                }
                                val current = settingsRepository.observeProfile(activeUserId).first()
                                settingsRepository.saveProfile(
                                    userId = activeUserId,
                                    profile = current.copy(
                                        programName = program,
                                        currentSemesterLabel = period,
                                    ),
                                )
                            }
                        },
                    )

                    is RootScreenState.Main -> {
                        val isRemoteAccount = activeUserId != "local-user"
                        MainShell(
                        userId = activeUserId,
                        activePeriod = state.period,
                        activePeriodStore = activePeriodStore,
                        academicRepository = academicRepository,
                        summaryRepository = summaryRepository,
                        pensumRepository = pensumRepository,
                        documentRepository = documentRepository,
                        connectivityMonitor = connectivityMonitor,
                        planningRepository = planningRepository,
                        calendarRepository = calendarRepository,
                        integrationsRepository = integrationsRepository,
                        settingsRepository = settingsRepository,
                        initialCalendarWeekView = userPreferences.calendarInitialView.name == "Week",
                        pushNotificationsEnabled = userPreferences.pushNotificationsEnabled,
                        notifier = notifier,
                        clock = clock,
                        syncStatus = syncStatus,
                        isRemoteAccount = isRemoteAccount,
                        isRefreshing = manualRefreshing,
                        onRefresh = {
                            if (!manualRefreshing) {
                                scope.launch {
                                    manualRefreshing = true
                                    try {
                                        if (isRemoteAccount && connectivityMonitor.isOnline.value) {
                                            syncEngine.syncNow(activeUserId)
                                            settingsRepository.syncRemoteSettings(activeUserId)
                                            integrationsRepository.syncRemoteIntegrations(activeUserId)
                                        } else {
                                            delay(350L)
                                        }
                                        withContext(Dispatchers.Default) {
                                            onboardingStore.loadActivePeriod(activeUserId)
                                        }
                                    } finally {
                                        manualRefreshing = false
                                    }
                                }
                            }
                        },
                        onCreateAccountClick = {
                            scope.launch {
                                authRepository.logout()
                                resetClientSession(AuthDestination.Register)
                            }
                        },
                        onExportSubjectPdf = if (isRemoteAccount) {
                            { subjectId, subjectName ->
                                exportPdfHelper(
                                    fileName = "daio-materia-${sanitizePdfName(subjectName)}.pdf",
                                    fetch = { apiClient.exportSubjectPdf(subjectId) },
                                )
                            }
                        } else {
                            null
                        },
                        onExportProgramPdf = if (isRemoteAccount) {
                            { curriculumId, programName ->
                                val resolvedProgramId = withContext(Dispatchers.Default) {
                                    database.curriculumQueries.selectById(curriculumId)
                                        .executeAsOneOrNull()
                                        ?.institution_program_id
                                        ?.takeIf(String::isNotBlank)
                                } ?: resolveRemoteInstitutionProgramId(
                                    apiClient = apiClient,
                                    curriculumId = curriculumId,
                                    programName = programName,
                                )
                                if (resolvedProgramId == null) {
                                    "Este pensum es local y no tiene un programa en la nube asociado para exportar en PDF."
                                } else {
                                    exportPdfHelper(
                                        fileName = "daio-pensum-${sanitizePdfName(programName)}.pdf",
                                        fetch = { apiClient.exportProgramPdf(resolvedProgramId) },
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        onShareSubject = if (isRemoteAccount) {
                            { subjectId, toUsername ->
                                when (
                                    apiClient.shareAcademic(
                                        toUsername = toUsername,
                                        resourceType = "subject_bundle",
                                        resourceId = subjectId,
                                    )
                                ) {
                                    is AppResult.Success -> "Invitación enviada a $toUsername."
                                    is AppResult.Failure -> "No se pudo enviar la invitación. Verifica el correo y tu conexión."
                                }
                            }
                        } else {
                            null
                        },
                        onShareDocument = if (isRemoteAccount) {
                            { documentId, toUsername ->
                                when (
                                    apiClient.shareAcademic(
                                        toUsername = toUsername,
                                        resourceType = "document",
                                        resourceId = documentId,
                                    )
                                ) {
                                    is AppResult.Success -> "Documento enviado a $toUsername."
                                    is AppResult.Failure -> "No se pudo enviar el documento. Verifica el correo y tu conexión."
                                }
                            }
                        } else {
                            null
                        },
                        onShareTask = if (isRemoteAccount) {
                            { taskId, toUsername ->
                                when (
                                    apiClient.sharePlanning(
                                        toUsername = toUsername,
                                        resourceId = taskId,
                                    )
                                ) {
                                    is AppResult.Success -> "Tarea enviada a $toUsername."
                                    is AppResult.Failure -> "No se pudo enviar la tarea. Verifica el correo y tu conexión."
                                }
                            }
                        } else {
                            null
                        },
                        onLoadRemoteCatalog = if (isRemoteAccount) {
                            {
                                val instRes = apiClient.listInstitutions()
                                val progRes = apiClient.listPrograms()
                                val ipRes = apiClient.listInstitutionPrograms()
                                val currRes = apiClient.listCurriculums()
                                if (currRes is AppResult.Success) {
                                    val instMap = if (instRes is AppResult.Success) {
                                        instRes.value.associate { it.institution_id to it.institution_name }
                                    } else emptyMap()
                                    val progMap = if (progRes is AppResult.Success) {
                                        progRes.value.associate { it.program_id to it.program_name }
                                    } else emptyMap()
                                    val ipMap = if (ipRes is AppResult.Success) {
                                        ipRes.value.associateBy { it.institution_program_id }
                                    } else emptyMap()
                                    currRes.value.map { c ->
                                        val link = ipMap[c.fk_institution_degree_id]
                                        com.beckarby.daio.feature.academic.ui.screens.RemoteCatalogItemUi(
                                            curriculumId = c.curriculum_id,
                                            institutionName = link?.fk_institution_id?.let { instMap[it] } ?: "Institución",
                                            programName = link?.fk_program_id?.let { progMap[it] } ?: "Pensum ${c.curriculum_id.take(6)}",
                                            institutionId = link?.fk_institution_id,
                                            programId = link?.fk_program_id,
                                            institutionProgramId = c.fk_institution_degree_id,
                                        )
                                    } to null
                                } else {
                                    emptyList<com.beckarby.daio.feature.academic.ui.screens.RemoteCatalogItemUi>() to
                                        "No se pudo cargar el catálogo. Verifica tu conexión."
                                }
                            }
                        } else {
                            null
                        },
                        onImportRemoteCurriculum = if (isRemoteAccount) {
                            { item ->
                                when (val subjectsRes = apiClient.listCurriculumSubjects(item.curriculumId)) {
                                    is AppResult.Success -> {
                                        val remoteSubjects = subjectsRes.value
                                        val prelations = (apiClient.listCurriculumPrelations(item.curriculumId) as? AppResult.Success)
                                            ?.value
                                            .orEmpty()
                                        val codeBySubjectId = remoteSubjects.mapIndexed { idx, s ->
                                            val code = s.subject_code?.trim()?.takeIf(String::isNotBlank)?.uppercase()
                                                ?: "MAT-${(idx + 1).toString().padStart(2, '0')}"
                                            s.fk_subject_id to code
                                        }.toMap()
                                        val prereqCodesBySubseqId = prelations
                                            .groupBy { it.fk_subsequent_subject }
                                            .mapValues { (_, rels) ->
                                                rels.mapNotNull { codeBySubjectId[it.fk_prerequisite_subject] }.distinct()
                                            }
                                        val semesters = remoteSubjects
                                            .groupBy { it.semester.coerceAtLeast(1) }
                                            .toList()
                                            .sortedBy { it.first }
                                            .map { (semNum, semSubjects) ->
                                                com.beckarby.daio.feature.academic.domain.usecase.PensumSemesterSnapshot(
                                                    name = "Semestre $semNum",
                                                    semesterNumber = semNum,
                                                    isProjected = false,
                                                    courses = semSubjects.map { s ->
                                                        com.beckarby.daio.feature.academic.domain.usecase.PensumCourseSnapshot(
                                                            code = codeBySubjectId[s.fk_subject_id] ?: "MAT-01",
                                                            name = s.subject_name,
                                                            credits = s.credits.coerceAtLeast(1),
                                                            isElective = s.is_elective,
                                                            prerequisiteCodes = prereqCodesBySubseqId[s.fk_subject_id].orEmpty(),
                                                            remoteSubjectCurriculumId = s.subject_curriculum_id,
                                                            remoteSubjectId = s.fk_subject_id,
                                                        )
                                                    },
                                                )
                                            }
                                        val snapshot = com.beckarby.daio.feature.academic.domain.usecase.PensumSnapshot(
                                            shareCode = item.curriculumId.take(8).uppercase(),
                                            programName = item.programName,
                                            curriculumName = "Pensum ${item.programName}",
                                            semesters = semesters,
                                            teachers = emptyList(),
                                            institutionName = item.institutionName,
                                            remoteCurriculumId = item.curriculumId,
                                            remoteInstitutionId = item.institutionId,
                                            remoteProgramId = item.programId,
                                            remoteInstitutionProgramId = item.institutionProgramId,
                                        )
                                        when (val imported = pensumRepository.importSnapshot(activeUserId, snapshot)) {
                                            is AppResult.Success -> imported.value to null
                                            is AppResult.Failure -> null to "No se pudo guardar el pensum en local."
                                        }
                                    }
                                    is AppResult.Failure -> null to "No se pudieron descargar las materias del pensum."
                                }
                            }
                        } else {
                            null
                        },
                        onLoadIncomingShares = if (isRemoteAccount) {
                            {
                                when (val res = apiClient.listIncomingShares()) {
                                    is AppResult.Success -> {
                                        res.value.map {
                                            com.beckarby.daio.feature.planning.presentation.ShareOfferUi(
                                                offerId = it.offer_id,
                                                domain = it.domain,
                                                resourceType = it.resource_type,
                                                title = it.title,
                                                fromUsername = it.from_username,
                                                createdAt = it.created_at,
                                            )
                                        } to null
                                    }
                                    is AppResult.Failure ->
                                        emptyList<com.beckarby.daio.feature.planning.presentation.ShareOfferUi>() to
                                            "No se pudieron cargar las invitaciones. Verifica tu conexión."
                                }
                            }
                        } else {
                            null
                        },
                        onAcceptShare = if (isRemoteAccount) {
                            { offerId ->
                                when (apiClient.acceptShare(offerId, state.period.id)) {
                                    is AppResult.Success -> {
                                        syncEngine.syncNow(activeUserId)
                                        null
                                    }
                                    is AppResult.Failure -> "No se pudo aceptar la invitación."
                                }
                            }
                        } else {
                            null
                        },
                        onRejectShare = if (isRemoteAccount) {
                            { offerId ->
                                when (apiClient.rejectShare(offerId)) {
                                    is AppResult.Success -> null
                                    is AppResult.Failure -> "No se pudo rechazar la invitación."
                                }
                            }
                        } else {
                            null
                        },
                        onUpdateActivePeriod = { periodName, totalWeeks, currentWeek ->
                            scope.launch {
                                withContext(Dispatchers.Default) {
                                    onboardingStore.updateActivePeriod(
                                        userId = activeUserId,
                                        periodName = periodName,
                                        totalWeeks = totalWeeks,
                                        currentWeek = currentWeek,
                                    )
                                    syncEngine.refreshPendingStatus(activeUserId)
                                }
                            }
                        },
                        onLogoutClick = {
                            scope.launch {
                                val closingUserId = activeUserId
                                authRepository.logout()
                                if (closingUserId != "local-user") {
                                    settingsRepository.clearLocalUserData(closingUserId)
                                }
                                resetClientSession(AuthDestination.Welcome)
                            }
                        },
                        onAccountDeleted = {
                            scope.launch {
                                authRepository.logout()
                                resetClientSession(AuthDestination.Welcome)
                            }
                        },
                    )
                    }
                }
            }
        }
    }
}

private sealed interface RootScreenState {
    data object Auth : RootScreenState
    data object LoadingPeriod : RootScreenState
    data object FirstUse : RootScreenState
    data class Main(val period: ActivePeriod) : RootScreenState
}

private fun sanitizePdfName(raw: String): String =
    raw.trim()
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')
        .ifBlank { "reporte" }
        .take(40)

private suspend fun resolveRemoteInstitutionProgramId(
    apiClient: com.beckarby.daio.core.network.DaioApiClient,
    curriculumId: String,
    programName: String,
): String? {
    val currs = (apiClient.listCurriculums() as? AppResult.Success)?.value.orEmpty()
    currs.firstOrNull { it.curriculum_id == curriculumId }?.let { return it.fk_institution_degree_id }
    val normalizedName = programName.trim()
    if (normalizedName.isBlank()) return null
    val progs = (apiClient.listPrograms() as? AppResult.Success)?.value.orEmpty()
    val matchingProgIds = progs
        .filter { it.program_name.trim().equals(normalizedName, ignoreCase = true) }
        .map { it.program_id }
        .toSet()
    if (matchingProgIds.isEmpty()) return null
    val links = (apiClient.listInstitutionPrograms() as? AppResult.Success)?.value.orEmpty()
    return links.firstOrNull { it.fk_program_id in matchingProgIds }?.institution_program_id
}

private suspend fun exportPdfHelper(
    fileName: String,
    fetch: suspend () -> AppResult<ByteArray>,
): String? {
    val result = fetch()
    return when (result) {
        is AppResult.Success -> {
            val actions = com.beckarby.daio.core.platform.createPlatformDocumentActions()
            val savedPath = actions.writeDocumentBytes(fileName, result.value)
                ?: return "No se pudo guardar el PDF en el dispositivo."
            val opened = actions.openDocument(savedPath, fileName)
            if (opened) null else "PDF guardado como $fileName (no se encontró un visor PDF instalado)."
        }
        is AppResult.Failure -> when (val err = result.error) {
            is com.beckarby.daio.core.common.AppError.Network ->
                "Sin conexión con el servidor para generar el PDF."
            is com.beckarby.daio.core.common.AppError.Unauthorized ->
                "Inicia sesión en línea para exportar el PDF."
            is com.beckarby.daio.core.common.AppError.Validation -> err.message
            is com.beckarby.daio.core.common.AppError.Unknown ->
                err.message ?: "El servidor no pudo generar el PDF."
        }
    }
}
