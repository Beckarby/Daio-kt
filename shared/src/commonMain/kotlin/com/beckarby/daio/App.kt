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
import com.beckarby.daio.core.platform.InMemoryNotifier
import com.beckarby.daio.core.platform.MutableConnectivityMonitor
import com.beckarby.daio.core.platform.createPersistentSecureStorage
import com.beckarby.daio.core.sync.HttpRemoteSyncGateway
import com.beckarby.daio.core.sync.InMemoryAcademicSyncGateway
import com.beckarby.daio.core.sync.InMemoryEventSyncGateway
import com.beckarby.daio.core.sync.InMemoryPlanningSyncGateway
import com.beckarby.daio.core.sync.InMemoryTeacherSyncGateway
import com.beckarby.daio.core.sync.SyncEngine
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
    val connectivityMonitor = remember { MutableConnectivityMonitor(initialOnline = true) }
    val notifier = remember { InMemoryNotifier() }
    val clock = remember { SystemDaioClock() }
    val idGenerator = remember { UuidIdGenerator() }
    val activePeriodStore = remember { ActivePeriodStore() }
    val onboardingStore = remember {
        OnboardingLocalStore(
            database = database,
            activePeriodStore = activePeriodStore,
            idGenerator = idGenerator,
            clock = clock,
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
        )
    }
    val calendarRepository = remember {
        SqlCalendarRepository(
            database = database,
            idGenerator = idGenerator,
            clock = clock,
            syncEngine = syncEngine,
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
    var periodLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val initialToken = secureStorage.getToken()
        if (initialToken == "daio-offline-session") {
            withContext(Dispatchers.Default) {
                onboardingStore.loadActivePeriod(activeUserId)
            }
            if (activePeriodStore.activePeriod.value == null) {
                authRepository.logout()
            }
        } else if (!initialToken.isNullOrBlank() && !initialToken.startsWith("daio-token-")) {
            when (val me = apiClient.getCurrentUser()) {
                is AppResult.Success -> {
                    val resolvedId = me.value.users_id.ifBlank { "local-user" }
                    activeUserId = resolvedId
                    settingsRepository.syncRemoteSettings(resolvedId)
                    integrationsRepository.syncRemoteIntegrations(resolvedId)
                    syncEngine.syncNow(resolvedId)
                }
                is AppResult.Failure -> Unit
            }
        }
    }

    LaunchedEffect(isAuthenticated, activeUserId) {
        if (isAuthenticated) {
            withContext(Dispatchers.Default) {
                onboardingStore.loadActivePeriod(activeUserId)
            }
            periodLoaded = true
        } else {
            periodLoaded = false
        }
    }

    LaunchedEffect(authRepository, sessionExpiryBus) {
        merge(authRepository.sessionExpiredEvents, sessionExpiryBus.events).collect {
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
                            val resolvedUserId = session.userId.ifBlank { "local-user" }
                            activeUserId = resolvedUserId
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
                        },
                        initialDestination = AuthDestination.Welcome,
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
                        onComplete = { program, curriculum, period, totalWeeks, currentWeek ->
                            scope.launch {
                                withContext(Dispatchers.Default) {
                                    onboardingStore.completeFirstUse(
                                        userId = activeUserId,
                                        programName = program,
                                        curriculumName = curriculum,
                                        periodName = period,
                                        totalWeeks = totalWeeks,
                                        currentWeek = currentWeek,
                                    )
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

                    is RootScreenState.Main -> MainShell(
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
                        notifier = notifier,
                        clock = clock,
                        syncStatus = syncStatus,
                        onSyncNowClick = { scope.launch { syncEngine.syncNow(activeUserId) } },
                        onLogoutClick = {
                            scope.launch {
                                authRepository.logout()
                                activeUserId = "local-user"
                            }
                        },
                        onAccountDeleted = {
                            scope.launch {
                                activePeriodStore.set(null)
                                authRepository.logout()
                                activeUserId = "local-user"
                            }
                        },
                    )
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
