package com.beckarby.daio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beckarby.daio.core.platform.Notifier
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.beckarby.daio.core.common.ActivePeriod
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.designsystem.components.DaioBanner
import com.beckarby.daio.core.designsystem.components.DaioBannerVariant
import com.beckarby.daio.core.designsystem.components.DaioBottomBar
import com.beckarby.daio.core.designsystem.components.DaioBottomBarItem
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.theme.daioOverlayTransitionSpec
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.core.network.GoogleOAuthConfig
import com.beckarby.daio.core.network.GoogleOAuthDeepLinkBus
import com.beckarby.daio.core.platform.ConnectivityMonitor
import com.beckarby.daio.core.platform.createPlatformExternalBrowser
import com.beckarby.daio.core.sync.SyncStatus
import com.beckarby.daio.feature.academic.domain.repository.AcademicRepository
import com.beckarby.daio.feature.academic.domain.repository.AcademicSummaryRepository
import com.beckarby.daio.feature.academic.domain.repository.DocumentRepository
import com.beckarby.daio.feature.academic.domain.repository.PensumRepository
import com.beckarby.daio.feature.academic.navigation.AcademicFlow
import com.beckarby.daio.feature.academic.ui.screens.RemoteCatalogItemUi
import com.beckarby.daio.feature.academic.navigation.SummaryFlow
import com.beckarby.daio.feature.planning.domain.repository.CalendarRepository
import com.beckarby.daio.feature.planning.domain.repository.IntegrationsRepository
import com.beckarby.daio.feature.planning.domain.repository.PlanningRepository
import com.beckarby.daio.feature.planning.navigation.CalendarFlow
import com.beckarby.daio.feature.planning.navigation.PlanningFlow
import com.beckarby.daio.feature.planning.presentation.NotificationsViewModel
import com.beckarby.daio.feature.planning.presentation.SearchLabelsViewModel
import com.beckarby.daio.feature.planning.presentation.ShareOfferUi
import com.beckarby.daio.feature.planning.ui.screens.NotificationsScreen
import com.beckarby.daio.feature.planning.ui.screens.UnifiedSearchScreen
import com.beckarby.daio.feature.settings.domain.repository.SettingsRepository
import com.beckarby.daio.feature.settings.navigation.SettingsDestination
import com.beckarby.daio.feature.settings.navigation.SettingsFlow

sealed interface MainOverlay {
    data object None : MainOverlay
    data object Search : MainOverlay
    data object Notifications : MainOverlay
    data class TaskDetail(val taskId: String) : MainOverlay
    data class SubjectDetail(val subjectId: String) : MainOverlay
}

enum class MainTab(val id: String, val label: String) {
    Summary("summary", "Resumen"),
    Subjects("subjects", "Materias"),
    Tasks("tasks", "Tareas"),
    Calendar("calendar", "Calendario"),
    Settings("settings", "Ajustes"),
}

@Composable
internal fun MainShell(
    userId: String,
    activePeriod: ActivePeriod,
    activePeriodStore: ActivePeriodStore,
    academicRepository: AcademicRepository,
    summaryRepository: AcademicSummaryRepository,
    pensumRepository: PensumRepository,
    documentRepository: DocumentRepository,
    connectivityMonitor: ConnectivityMonitor,
    planningRepository: PlanningRepository,
    calendarRepository: CalendarRepository,
    integrationsRepository: IntegrationsRepository,
    settingsRepository: SettingsRepository,
    initialCalendarWeekView: Boolean,
    notifier: Notifier,
    clock: DaioClock,
    syncStatus: SyncStatus,
    onSyncNowClick: () -> Unit,
    onExportSubjectPdf: (suspend (subjectId: String, subjectName: String) -> String?)? = null,
    onExportProgramPdf: (suspend (curriculumId: String, programName: String) -> String?)? = null,
    onShareSubject: (suspend (subjectId: String, toUsername: String) -> String?)? = null,
    onLoadRemoteCatalog: (suspend () -> Pair<List<RemoteCatalogItemUi>, String?>)? = null,
    onImportRemoteCurriculum: (suspend (RemoteCatalogItemUi) -> Pair<String?, String?>)? = null,
    onLoadIncomingShares: (suspend () -> Pair<List<ShareOfferUi>, String?>)? = null,
    onAcceptShare: (suspend (String) -> String?)? = null,
    onRejectShare: (suspend (String) -> String?)? = null,
    onLogoutClick: () -> Unit,
    onAccountDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(MainTab.Summary) }
    val pagerState = rememberPagerState(
        initialPage = selectedTab.ordinal,
        pageCount = { MainTab.entries.size },
    )
    var hideMainChrome by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf<MainOverlay>(MainOverlay.None) }
    var settingsStartDestination by remember { mutableStateOf<SettingsDestination>(SettingsDestination.Home) }
    var incomingShares by remember { mutableStateOf<List<ShareOfferUi>>(emptyList()) }
    var isLoadingShares by remember { mutableStateOf(false) }
    var sharesFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedTab) {
        if (pagerState.currentPage != selectedTab.ordinal) {
            pagerState.animateScrollToPage(
                page = selectedTab.ordinal,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            )
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val settledTab = MainTab.entries[page]
                if (settledTab != selectedTab) {
                    selectedTab = settledTab
                    if (settledTab == MainTab.Settings) {
                        settingsStartDestination = SettingsDestination.Home
                        hideMainChrome = false
                    }
                }
            }
    }
    var showGoogleConnectDialog by remember { mutableStateOf(false) }
    var googleAuthInput by remember { mutableStateOf("") }
    var googleConnectError by remember { mutableStateOf<String?>(null) }
    var googleConnecting by remember { mutableStateOf(false) }
    val externalBrowser = remember { createPlatformExternalBrowser() }
    val scope = rememberCoroutineScope()
    val googleState by integrationsRepository.observeGoogleIntegration(userId).collectAsState(
        initial = com.beckarby.daio.feature.planning.domain.model.GoogleIntegrationState(),
    )

    AnimatedContent(
        targetState = overlay,
        transitionSpec = { daioOverlayTransitionSpec() },
        label = "mainOverlay",
    ) { activeOverlay ->
        when (activeOverlay) {
            MainOverlay.Search -> {
                val searchVm: SearchLabelsViewModel = viewModel(key = "search-$userId") {
                    SearchLabelsViewModel(userId, integrationsRepository)
                }
                val searchState by searchVm.uiState.collectAsState()
                UnifiedSearchScreen(
                    state = searchState,
                    onBackClick = { overlay = MainOverlay.None },
                    onQueryChange = searchVm::onQueryChange,
                    onKindSelected = searchVm::selectKind,
                    onCreateLabel = searchVm::createLabel,
                    onDeleteLabel = searchVm::deleteLabel,
                    modifier = modifier,
                )
            }

            MainOverlay.Notifications -> {
                val notifVm: NotificationsViewModel = viewModel(key = "notif-$userId") {
                    NotificationsViewModel(userId, integrationsRepository, notifier, clock)
                }
                val notifState by notifVm.uiState.collectAsState()
                val notifScope = rememberCoroutineScope()
                fun refreshShares() {
                    val loader = onLoadIncomingShares ?: return
                    notifScope.launch {
                        isLoadingShares = true
                        val (offers, err) = loader()
                        incomingShares = offers
                        isLoadingShares = false
                        if (err != null) sharesFeedback = err
                    }
                }
                NotificationsScreen(
                    state = notifState,
                    onBackClick = { overlay = MainOverlay.None },
                    onMarkRead = notifVm::markRead,
                    onMarkAllRead = notifVm::markAllRead,
                    onSendTestNotification = {
                        notifVm.scheduleQuickOfflineReminder(
                            title = "Recordatorio de prueba",
                            body = "Las notificaciones locales de Daio están funcionando.",
                        )
                    },
                    incomingShares = incomingShares,
                    isLoadingShares = isLoadingShares,
                    sharesFeedback = sharesFeedback,
                    onRefreshShares = if (onLoadIncomingShares != null) ::refreshShares else null,
                    onAcceptShare = onAcceptShare?.let { accept ->
                        { offerId ->
                            notifScope.launch {
                                isLoadingShares = true
                                val err = accept(offerId)
                                isLoadingShares = false
                                if (err == null) {
                                    incomingShares = incomingShares.filterNot { it.offerId == offerId }
                                    sharesFeedback = "Invitación aceptada. Sincronizando datos..."
                                } else {
                                    sharesFeedback = err
                                }
                            }
                        }
                    },
                    onRejectShare = onRejectShare?.let { reject ->
                        { offerId ->
                            notifScope.launch {
                                isLoadingShares = true
                                val err = reject(offerId)
                                isLoadingShares = false
                                if (err == null) {
                                    incomingShares = incomingShares.filterNot { it.offerId == offerId }
                                } else {
                                    sharesFeedback = err
                                }
                            }
                        }
                    },
                    onDismissSharesFeedback = { sharesFeedback = null },
                    modifier = modifier,
                )
            }

            is MainOverlay.TaskDetail -> {
                PlanningFlow(
                    userId = userId,
                    repository = planningRepository,
                    activePeriodStore = activePeriodStore,
                    clock = clock,
                    openTaskDetailId = activeOverlay.taskId,
                    onBackFromInitialDetail = { overlay = MainOverlay.None },
                )
            }

            is MainOverlay.SubjectDetail -> {
                AcademicFlow(
                    userId = userId,
                    repository = academicRepository,
                    pensumRepository = pensumRepository,
                    documentRepository = documentRepository,
                    connectivityMonitor = connectivityMonitor,
                    activePeriodStore = activePeriodStore,
                    openSubjectDetailId = activeOverlay.subjectId,
                    onBackFromInitialDetail = { overlay = MainOverlay.None },
                    onExportSubjectPdf = onExportSubjectPdf,
                    onExportProgramPdf = onExportProgramPdf,
                    onShareSubject = onShareSubject,
                    onLoadRemoteCatalog = onLoadRemoteCatalog,
                    onImportRemoteCurriculum = onImportRemoteCurriculum,
                )
            }

            MainOverlay.None -> {
                val strings = DaioTheme.strings
                val bottomItems = remember(strings) {
                    listOf(
                        DaioBottomBarItem(MainTab.Summary.id, strings.tabSummary) {
                            Icon(DaioIcons.SummaryGrid, contentDescription = null)
                        },
                        DaioBottomBarItem(MainTab.Subjects.id, strings.tabSubjects) {
                            Icon(DaioIcons.BookOpen, contentDescription = null)
                        },
                        DaioBottomBarItem(MainTab.Tasks.id, strings.tabTasks) {
                            Icon(DaioIcons.TaskCheck, contentDescription = null)
                        },
                        DaioBottomBarItem(MainTab.Calendar.id, strings.tabCalendar) {
                            Icon(DaioIcons.Calendar, contentDescription = null)
                        },
                        DaioBottomBarItem(MainTab.Settings.id, strings.tabSettings) {
                            Icon(DaioIcons.Settings, contentDescription = null)
                        },
                    )
                }

                val isFlowTab = selectedTab == MainTab.Summary ||
                    selectedTab == MainTab.Subjects ||
                    selectedTab == MainTab.Tasks ||
                    selectedTab == MainTab.Calendar ||
                    selectedTab == MainTab.Settings

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (!hideMainChrome || !isFlowTab) {
                val tabTitle = when (selectedTab) {
                    MainTab.Summary -> strings.tabSummary
                    MainTab.Subjects -> strings.tabSubjects
                    MainTab.Tasks -> strings.tabTasks
                    MainTab.Calendar -> strings.tabCalendar
                    MainTab.Settings -> strings.settingsTitle
                }
                DaioTopBar(
                    title = tabTitle,
                    centered = false,
                    actions = {
                        IconButton(onClick = { overlay = MainOverlay.Search }) {
                            Icon(DaioIcons.Search, contentDescription = "Búsqueda unificada")
                        }
                        IconButton(onClick = { overlay = MainOverlay.Notifications }) {
                            Icon(DaioIcons.Bell, contentDescription = "Notificaciones")
                        }
                        IconButton(
                            onClick = {
                                settingsStartDestination = SettingsDestination.Profile
                                selectedTab = MainTab.Settings
                            },
                        ) {
                            Icon(DaioIcons.Person, contentDescription = "Perfil de usuario")
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (!hideMainChrome || !isFlowTab) {
                DaioBottomBar(
                    items = bottomItems,
                    selectedId = MainTab.entries[pagerState.currentPage].id,
                    onItemSelected = { id ->
                        val nextTab = MainTab.entries.firstOrNull { it.id == id } ?: MainTab.Summary
                        if (nextTab == MainTab.Settings) {
                            settingsStartDestination = SettingsDestination.Home
                            hideMainChrome = false
                        }
                        selectedTab = nextTab
                    },
                )
            }
        },
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !hideMainChrome,
                    beyondViewportPageCount = 0,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val tab = MainTab.entries[page]
                    when (tab) {
                        MainTab.Summary -> SummaryFlow(
                            userId = userId,
                            summaryRepository = summaryRepository,
                            activePeriodStore = activePeriodStore,
                            onSubScreenChanged = { if (selectedTab == tab) hideMainChrome = it },
                        )

                        MainTab.Subjects -> AcademicFlow(
                            userId = userId,
                            repository = academicRepository,
                            pensumRepository = pensumRepository,
                            documentRepository = documentRepository,
                            connectivityMonitor = connectivityMonitor,
                            activePeriodStore = activePeriodStore,
                            onExportSubjectPdf = onExportSubjectPdf,
                            onExportProgramPdf = onExportProgramPdf,
                            onShareSubject = onShareSubject,
                            onLoadRemoteCatalog = onLoadRemoteCatalog,
                            onImportRemoteCurriculum = onImportRemoteCurriculum,
                            onSubScreenChanged = { if (selectedTab == tab) hideMainChrome = it },
                        )

                        MainTab.Tasks -> PlanningFlow(
                            userId = userId,
                            repository = planningRepository,
                            activePeriodStore = activePeriodStore,
                            clock = clock,
                            onSubScreenChanged = { if (selectedTab == tab) hideMainChrome = it },
                        )

                        MainTab.Calendar -> CalendarFlow(
                            userId = userId,
                            calendarRepository = calendarRepository,
                            planningRepository = planningRepository,
                            activePeriodStore = activePeriodStore,
                            clock = clock,
                            googleConnected = googleState.connected,
                            initialWeekView = initialCalendarWeekView,
                            onSyncGoogleClick = onSyncNowClick,
                            onOpenTaskDetail = { taskId ->
                                overlay = MainOverlay.TaskDetail(taskId)
                            },
                            onOpenSubjectDetail = { subjectId ->
                                overlay = MainOverlay.SubjectDetail(subjectId)
                            },
                            onSubScreenChanged = { if (selectedTab == tab) hideMainChrome = it },
                        )

                        MainTab.Settings -> SettingsFlow(
                            userId = userId,
                            repository = settingsRepository,
                            activePeriodStore = activePeriodStore,
                            syncStatus = syncStatus,
                            googleConnected = googleState.connected,
                            onToggleGoogleCalendar = { connect ->
                                if (connect) {
                                    googleAuthInput = ""
                                    googleConnectError = null
                                    showGoogleConnectDialog = true
                                } else {
                                    scope.launch {
                                        integrationsRepository.disconnectGoogleCalendar(userId)
                                    }
                                }
                            },
                            onSyncNowClick = onSyncNowClick,
                            onLogoutClick = onLogoutClick,
                            onAccountDeleted = onAccountDeleted,
                            initialDestination = settingsStartDestination,
                            onSubScreenChanged = { if (selectedTab == tab) hideMainChrome = it },
                        )
                    }
                }
            }
        }
    }
            }
        }
    }

    val pendingOAuthCallback by GoogleOAuthDeepLinkBus.pending.collectAsState()
    LaunchedEffect(pendingOAuthCallback, userId) {
        val event = pendingOAuthCallback ?: return@LaunchedEffect
        GoogleOAuthDeepLinkBus.consume()
        val code = event.code
        if (!code.isNullOrBlank()) {
            googleAuthInput = code
            googleConnectError = null
            googleConnecting = true
            val result = integrationsRepository.connectGoogleCalendar(
                userId = userId,
                authCode = code,
                redirectUri = GoogleOAuthConfig.REDIRECT_URI,
            )
            googleConnecting = false
            when (result) {
                is AppResult.Success -> showGoogleConnectDialog = false
                is AppResult.Failure -> {
                    showGoogleConnectDialog = true
                    googleConnectError = "No se pudo vincular automáticamente con el servidor."
                }
            }
        } else if (!event.error.isNullOrBlank()) {
            showGoogleConnectDialog = true
            googleConnectError = "Autorización cancelada o rechazada (${event.error})."
        }
    }

    if (showGoogleConnectDialog) {
        val isEnglish = DaioTheme.strings.tabSettings == "Settings"
        AlertDialog(
            onDismissRequest = { if (!googleConnecting) showGoogleConnectDialog = false },
            title = {
                Text(if (isEnglish) "Connect Google Calendar" else "Conectar Google Calendar")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                    Text(
                        text = if (isEnglish) {
                            "1. Tap Authorize with Google — after approving you will return to DAIO automatically.\n2. If your browser does not redirect back, paste the redirect URL or code below."
                        } else {
                            "1. Toca Autorizar con Google: al aprobar volverás automáticamente a DAIO.\n2. Si tu navegador no redirige, pega la URL o código abajo."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DaioButton(
                        text = if (isEnglish) "Authorize with Google" else "Autorizar con Google",
                        onClick = { externalBrowser.openUrl(GoogleOAuthConfig.buildAuthorizationUrl()) },
                        variant = DaioButtonVariant.Secondary,
                    )
                    DaioTextField(
                        value = googleAuthInput,
                        onValueChange = {
                            googleAuthInput = it
                            googleConnectError = null
                        },
                        label = if (isEnglish) "Redirect URL or code" else "URL de redirección o código",
                        placeholder = "daio://oauth/google?code=...",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (googleConnectError != null) {
                        Text(
                            text = googleConnectError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    TextButton(
                        onClick = {
                            scope.launch {
                                googleConnecting = true
                                integrationsRepository.connectGoogleCalendar(userId, "oauth-local-demo")
                                googleConnecting = false
                                showGoogleConnectDialog = false
                            }
                        },
                        enabled = !googleConnecting,
                    ) {
                        Text(if (isEnglish) "Use local offline mode" else "Usar modo local sin servidor")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !googleConnecting,
                    onClick = {
                        val code = GoogleOAuthConfig.extractAuthCode(googleAuthInput)
                        if (code == null) {
                            googleConnectError = if (isEnglish) {
                                "Paste a valid Google authorization code or redirect URL."
                            } else {
                                "Pega un código de autorización o URL de redirección válida."
                            }
                            return@TextButton
                        }
                        scope.launch {
                            googleConnecting = true
                            val result = integrationsRepository.connectGoogleCalendar(
                                userId = userId,
                                authCode = code,
                                redirectUri = GoogleOAuthConfig.REDIRECT_URI,
                            )
                            googleConnecting = false
                            when (result) {
                                is AppResult.Success -> showGoogleConnectDialog = false
                                is AppResult.Failure -> {
                                    googleConnectError = if (isEnglish) {
                                        "Could not link with backend. Check server connection and try again."
                                    } else {
                                        "No se pudo vincular con el backend. Verifica que el servidor esté activo."
                                    }
                                }
                            }
                        }
                    },
                ) {
                    Text(if (isEnglish) "Connect" else "Vincular")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !googleConnecting,
                    onClick = { showGoogleConnectDialog = false },
                ) {
                    Text(DaioTheme.strings.cancelLabel)
                }
            },
        )
    }
}
