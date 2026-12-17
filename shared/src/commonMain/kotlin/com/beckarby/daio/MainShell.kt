package com.beckarby.daio

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.beckarby.daio.core.designsystem.theme.daioTabTransitionSpec
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.core.network.GoogleOAuthConfig
import com.beckarby.daio.core.platform.ConnectivityMonitor
import com.beckarby.daio.core.platform.createPlatformExternalBrowser
import com.beckarby.daio.core.sync.SyncStatus
import com.beckarby.daio.feature.academic.domain.repository.AcademicRepository
import com.beckarby.daio.feature.academic.domain.repository.AcademicSummaryRepository
import com.beckarby.daio.feature.academic.domain.repository.DocumentRepository
import com.beckarby.daio.feature.academic.domain.repository.PensumRepository
import com.beckarby.daio.feature.academic.navigation.AcademicFlow
import com.beckarby.daio.feature.academic.navigation.SummaryFlow
import com.beckarby.daio.feature.planning.domain.repository.CalendarRepository
import com.beckarby.daio.feature.planning.domain.repository.IntegrationsRepository
import com.beckarby.daio.feature.planning.domain.repository.PlanningRepository
import com.beckarby.daio.feature.planning.navigation.CalendarFlow
import com.beckarby.daio.feature.planning.navigation.PlanningFlow
import com.beckarby.daio.feature.planning.presentation.NotificationsViewModel
import com.beckarby.daio.feature.planning.presentation.SearchLabelsViewModel
import com.beckarby.daio.feature.planning.ui.screens.NotificationsScreen
import com.beckarby.daio.feature.planning.ui.screens.UnifiedSearchScreen
import com.beckarby.daio.feature.settings.domain.repository.SettingsRepository
import com.beckarby.daio.feature.settings.navigation.SettingsDestination
import com.beckarby.daio.feature.settings.navigation.SettingsFlow

enum class MainOverlay {
    None,
    Search,
    Notifications,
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
    onLogoutClick: () -> Unit,
    onAccountDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(MainTab.Summary) }
    var hideMainChrome by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf(MainOverlay.None) }
    var settingsStartDestination by remember { mutableStateOf<SettingsDestination>(SettingsDestination.Home) }
    var pendingSubjectDetailId by remember { mutableStateOf<String?>(null) }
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
                NotificationsScreen(
                    state = notifState,
                    onBackClick = { overlay = MainOverlay.None },
                    onMarkRead = notifVm::markRead,
                    onMarkAllRead = notifVm::markAllRead,
                    modifier = modifier,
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
                    centered = true,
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
                    selectedId = selectedTab.id,
                    onItemSelected = { id ->
                        selectedTab = MainTab.entries.firstOrNull { it.id == id } ?: MainTab.Summary
                        if (selectedTab == MainTab.Settings) {
                            settingsStartDestination = SettingsDestination.Home
                            hideMainChrome = false
                        }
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
                if (syncStatus != SyncStatus.Synced) {
                    SyncStatusBanner(
                        status = syncStatus,
                        onSyncNowClick = onSyncNowClick,
                        modifier = Modifier.padding(horizontal = DaioSpacing.lg, vertical = DaioSpacing.xs),
                    )
                }

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { daioTabTransitionSpec() },
                    label = "mainTab",
                ) { tab ->
                    when (tab) {
                        MainTab.Summary -> SummaryFlow(
                            userId = userId,
                            summaryRepository = summaryRepository,
                            activePeriodStore = activePeriodStore,
                            onSubScreenChanged = { hideMainChrome = it },
                        )

                        MainTab.Subjects -> AcademicFlow(
                            userId = userId,
                            repository = academicRepository,
                            pensumRepository = pensumRepository,
                            documentRepository = documentRepository,
                            connectivityMonitor = connectivityMonitor,
                            activePeriodStore = activePeriodStore,
                            openSubjectDetailId = pendingSubjectDetailId,
                            onSubjectDetailConsumed = { pendingSubjectDetailId = null },
                            onSubScreenChanged = { hideMainChrome = it },
                        )

                        MainTab.Tasks -> PlanningFlow(
                            userId = userId,
                            repository = planningRepository,
                            activePeriodStore = activePeriodStore,
                            onSubScreenChanged = { hideMainChrome = it },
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
                            onOpenSubjectDetail = { subjectId ->
                                pendingSubjectDetailId = subjectId
                                selectedTab = MainTab.Subjects
                            },
                            onSubScreenChanged = { hideMainChrome = it },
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
                            onSubScreenChanged = { hideMainChrome = it },
                        )
                    }
                }
            }
        }
    }
            }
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
                            "1. Authorize DAIO in your browser.\n2. Copy the redirect URL (http://localhost:9080/?code=...) or code and paste it below."
                        } else {
                            "1. Autoriza DAIO en tu navegador.\n2. Copia la URL de redirección (http://localhost:9080/?code=...) o el código y pégalo aquí."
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
                        placeholder = "http://localhost:9080/?code=...",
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

@Composable
private fun SyncStatusBanner(
    status: SyncStatus,
    onSyncNowClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = DaioTheme.strings
    when (status) {
        SyncStatus.Synced -> Unit
        SyncStatus.Syncing -> DaioBanner(
            message = strings.syncSyncing,
            variant = DaioBannerVariant.Info,
            modifier = modifier,
        )
        is SyncStatus.Pending -> DaioBanner(
            message = "${strings.syncAction}: ${status.count}",
            variant = DaioBannerVariant.Warning,
            actionLabel = strings.syncAction,
            onActionClick = onSyncNowClick,
            modifier = modifier,
        )
        SyncStatus.Offline -> DaioBanner(
            message = strings.syncOffline,
            variant = DaioBannerVariant.Warning,
            modifier = modifier,
        )
        is SyncStatus.Error -> DaioBanner(
            message = status.message,
            variant = DaioBannerVariant.Error,
            actionLabel = strings.syncRetry,
            onActionClick = onSyncNowClick,
            modifier = modifier,
        )
    }
}
