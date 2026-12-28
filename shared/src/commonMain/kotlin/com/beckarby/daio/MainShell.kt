package com.beckarby.daio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beckarby.daio.core.platform.LocalReminderNotification
import com.beckarby.daio.core.platform.NotificationDeepLinkBus
import com.beckarby.daio.core.platform.Notifier
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
import com.beckarby.daio.core.designsystem.components.DaioNavigationRail
import com.beckarby.daio.core.designsystem.theme.daioOverlayTransitionSpec
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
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
    data class Notifications(val openInvitations: Boolean = false) : MainOverlay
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

@OptIn(ExperimentalMaterial3Api::class)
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
    pushNotificationsEnabled: Boolean = true,
    notifier: Notifier,
    clock: DaioClock,
    syncStatus: SyncStatus,
    isRemoteAccount: Boolean,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onCreateAccountClick: () -> Unit,
    onExportSubjectPdf: (suspend (subjectId: String, subjectName: String) -> String?)? = null,
    onExportProgramPdf: (suspend (curriculumId: String, programName: String) -> String?)? = null,
    onShareSubject: (suspend (subjectId: String, toUsername: String) -> String?)? = null,
    onShareDocument: (suspend (documentId: String, toUsername: String) -> String?)? = null,
    onShareTask: (suspend (taskId: String, toUsername: String) -> String?)? = null,
    onLoadRemoteCatalog: (suspend () -> Pair<List<RemoteCatalogItemUi>, String?>)? = null,
    onImportRemoteCurriculum: (suspend (RemoteCatalogItemUi) -> Pair<String?, String?>)? = null,
    onLoadIncomingShares: (suspend () -> Pair<List<ShareOfferUi>, String?>)? = null,
    onAcceptShare: (suspend (String) -> String?)? = null,
    onRejectShare: (suspend (String) -> String?)? = null,
    onUpdateActivePeriod: ((name: String, totalWeeks: Int, currentWeek: Int) -> Unit)? = null,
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
    var incomingShares by remember(userId) { mutableStateOf<List<ShareOfferUi>>(emptyList()) }
    var isLoadingShares by remember(userId) { mutableStateOf(false) }
    var sharesFeedback by remember(userId) { mutableStateOf<String?>(null) }
    val notifiedShareOfferIds = remember(userId) { mutableSetOf<String>() }
    val localNotifications by integrationsRepository.observeNotifications(userId)
        .collectAsState(initial = emptyList())
    val unreadNotificationsCount = remember(localNotifications) {
        localNotifications.count { !it.isRead }
    }
    val hasBellBadge = unreadNotificationsCount > 0 || incomingShares.isNotEmpty()
    val latestStrings by rememberUpdatedState(DaioTheme.strings)
    val latestPushEnabled by rememberUpdatedState(pushNotificationsEnabled)

    suspend fun pollIncomingSharesAndNotify() {
        val loader = onLoadIncomingShares ?: return
        if (!isRemoteAccount || !connectivityMonitor.isOnline.value) return
        val (offers, err) = loader()
        if (err != null) return
        incomingShares = offers
        if (latestPushEnabled) {
            offers.forEach { offer ->
                if (notifiedShareOfferIds.add(offer.offerId)) {
                    val resourcePhrase = when {
                        offer.resourceType.equals("document", ignoreCase = true) ->
                            latestStrings.tr("el documento", "the document")
                        offer.resourceType.equals("task", ignoreCase = true) ->
                            latestStrings.tr("la tarea", "the task")
                        offer.resourceType.equals("event", ignoreCase = true) ->
                            latestStrings.tr("el evento", "the event")
                        offer.domain.equals("planning", ignoreCase = true) ->
                            latestStrings.tr("la tarea", "the task")
                        else ->
                            latestStrings.tr("la materia", "the subject")
                    }
                    val title = latestStrings.tr("Nueva invitación en Daio", "New invitation in Daio")
                    val body = latestStrings.tr(
                        "${offer.fromUsername} te envió $resourcePhrase «${offer.title}».",
                        "${offer.fromUsername} sent you $resourcePhrase \"${offer.title}\".",
                    )
                    notifier.scheduleReminder(
                        LocalReminderNotification(
                            id = "share-invite:${offer.offerId}",
                            title = title,
                            body = body,
                            triggerAtMillis = clock.nowMillis(),
                            deepLinkUri = "daio://invitations",
                        ),
                    )
                }
            }
        } else {
            offers.forEach { notifiedShareOfferIds.add(it.offerId) }
        }
    }

    LaunchedEffect(userId, isRemoteAccount, onLoadIncomingShares != null) {
        if (!isRemoteAccount || onLoadIncomingShares == null) return@LaunchedEffect
        while (true) {
            pollIncomingSharesAndNotify()
            delay(20_000L)
        }
    }

    LaunchedEffect(userId, isRemoteAccount, onLoadIncomingShares != null) {
        if (!isRemoteAccount || onLoadIncomingShares == null) return@LaunchedEffect
        var wasOffline = false
        connectivityMonitor.isOnline.collect { online ->
            if (online) {
                if (wasOffline) {
                    wasOffline = false
                    pollIncomingSharesAndNotify()
                }
            } else {
                wasOffline = true
            }
        }
    }

    LaunchedEffect(userId) {
        NotificationDeepLinkBus.pendingRoute.collect { route ->
            if (route == "invitations") {
                NotificationDeepLinkBus.consume()
                overlay = MainOverlay.Notifications(openInvitations = true)
                pollIncomingSharesAndNotify()
            }
        }
    }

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

            is MainOverlay.Notifications -> {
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
                        offers.forEach { notifiedShareOfferIds.add(it.offerId) }
                        isLoadingShares = false
                        if (err != null) sharesFeedback = err
                    }
                }
                NotificationsScreen(
                    state = notifState,
                    onBackClick = { overlay = MainOverlay.None },
                    onMarkRead = notifVm::markRead,
                    onMarkAllRead = notifVm::markAllRead,
                    onDeleteNotification = notifVm::deleteNotification,
                    onSendTestNotification = {
                        notifVm.scheduleQuickOfflineReminder(
                            title = "Recordatorio de prueba",
                            body = "Las notificaciones locales de Daio están funcionando.",
                        )
                    },
                    incomingShares = incomingShares,
                    isLoadingShares = isLoadingShares,
                    sharesFeedback = sharesFeedback,
                    initialShowInvitationsTab = activeOverlay.openInvitations,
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
                    onShareTask = onShareTask,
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
                    onShareDocument = onShareDocument,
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

    val onSelectTabId: (String) -> Unit = { id ->
        val nextTab = MainTab.entries.firstOrNull { it.id == id } ?: MainTab.Summary
        if (nextTab == MainTab.Settings) {
            settingsStartDestination = SettingsDestination.Home
            hideMainChrome = false
        }
        selectedTab = nextTab
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpandedLayout = maxWidth >= 840.dp
        val pullToRefreshState = rememberPullToRefreshState()

        Scaffold(
            modifier = Modifier.fillMaxSize(),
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
                                Icon(DaioIcons.Search, contentDescription = strings.searchContentDesc)
                            }
                            IconButton(
                                onClick = {
                                    overlay = MainOverlay.Notifications(
                                        openInvitations = unreadNotificationsCount == 0 && incomingShares.isNotEmpty(),
                                    )
                                },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(DaioIcons.Bell, contentDescription = strings.notificationsContentDesc)
                                    if (hasBellBadge) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 2.dp, y = (-2).dp)
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFEF4444)),
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = {
                                    settingsStartDestination = SettingsDestination.Profile
                                    selectedTab = MainTab.Settings
                                },
                            ) {
                                Icon(DaioIcons.Person, contentDescription = strings.profileContentDesc)
                            }
                        },
                    )
                }
            },
            bottomBar = {
                if (!isExpandedLayout && (!hideMainChrome || !isFlowTab)) {
                    DaioBottomBar(
                        items = bottomItems,
                        selectedId = MainTab.entries[pagerState.currentPage].id,
                        onItemSelected = onSelectTabId,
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
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isExpandedLayout && (!hideMainChrome || !isFlowTab)) {
                        DaioNavigationRail(
                            items = bottomItems,
                            selectedId = MainTab.entries[pagerState.currentPage].id,
                            onItemSelected = onSelectTabId,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pullToRefresh(
                                isRefreshing = isRefreshing,
                                state = pullToRefreshState,
                                enabled = !hideMainChrome,
                                onRefresh = {
                                    onRefresh()
                                    scope.launch { pollIncomingSharesAndNotify() }
                                },
                            ),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .then(
                                    if (isExpandedLayout) {
                                        Modifier.widthIn(max = 960.dp).fillMaxWidth()
                                    } else {
                                        Modifier.fillMaxWidth()
                                    },
                                ),
                        ) {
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
                            onShareDocument = onShareDocument,
                            onLoadRemoteCatalog = onLoadRemoteCatalog,
                            onImportRemoteCurriculum = onImportRemoteCurriculum,
                            onSubScreenChanged = { if (selectedTab == tab) hideMainChrome = it },
                        )

                        MainTab.Tasks -> PlanningFlow(
                            userId = userId,
                            repository = planningRepository,
                            activePeriodStore = activePeriodStore,
                            clock = clock,
                            onShareTask = onShareTask,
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
                            isRemoteAccount = isRemoteAccount,
                            googleConnected = googleState.connected,
                            onToggleGoogleCalendar = { connect ->
                                if (connect) {
                                    googleConnectError = null
                                    showGoogleConnectDialog = true
                                } else {
                                    scope.launch {
                                        integrationsRepository.disconnectGoogleCalendar(userId)
                                    }
                                }
                            },
                            onCreateAccountClick = onCreateAccountClick,
                            onUpdateActivePeriod = onUpdateActivePeriod,
                            onLogoutClick = onLogoutClick,
                            onAccountDeleted = onAccountDeleted,
                            initialDestination = settingsStartDestination,
                            onSubScreenChanged = { if (selectedTab == tab) hideMainChrome = it },
                        )
                    }
                }
                        }
                        PullToRefreshDefaults.Indicator(
                            state = pullToRefreshState,
                            isRefreshing = isRefreshing,
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }
                }
            }
        }
    }
            }
        }
    }

    LaunchedEffect(userId) {
        GoogleOAuthDeepLinkBus.pending.collect { event ->
            if (event == null) return@collect
            GoogleOAuthDeepLinkBus.consume()
            val code = event.code
            if (!code.isNullOrBlank()) {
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
                        googleConnectError = when (val err = result.error) {
                            is com.beckarby.daio.core.common.AppError.Validation ->
                                err.message ?: "El código de Google fue rechazado por el servidor."
                            is com.beckarby.daio.core.common.AppError.Network ->
                                "No se pudo contactar al servidor para vincular Google Calendar."
                            is com.beckarby.daio.core.common.AppError.Unauthorized ->
                                "Tu sesión expiró. Inicia sesión nuevamente para vincular Google Calendar."
                            is com.beckarby.daio.core.common.AppError.Unknown ->
                                err.message ?: "No se pudo vincular automáticamente con el servidor."
                        }
                    }
                }
            } else if (!event.error.isNullOrBlank()) {
                showGoogleConnectDialog = true
                googleConnectError = "Autorización cancelada o rechazada (${event.error})."
            }
        }
    }

    if (showGoogleConnectDialog) {
        val isEnglish = DaioTheme.strings.tabSettings == "Settings"
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!googleConnecting) showGoogleConnectDialog = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = DaioSpacing.lg)
                    .padding(bottom = DaioSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
            ) {
                Text(
                    text = if (isEnglish) "Connect Google Calendar" else "Conectar Google Calendar",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = if (isEnglish) {
                        "Authorize access in Google to sync your events automatically. After approving, you will return to DAIO automatically."
                    } else {
                        "Autoriza el acceso en Google para sincronizar tus eventos automáticamente. Al aprobar, volverás a DAIO de forma automática."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (googleConnecting) {
                    Text(
                        text = if (isEnglish) "Linking your Google account..." else "Vinculando tu cuenta de Google...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (googleConnectError != null) {
                    Text(
                        text = googleConnectError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                DaioButton(
                    text = if (isEnglish) "Authorize with Google" else "Autorizar con Google",
                    enabled = !googleConnecting,
                    onClick = {
                        googleConnectError = null
                        externalBrowser.openUrl(GoogleOAuthConfig.buildAuthorizationUrl())
                    },
                    variant = DaioButtonVariant.Primary,
                )
                DaioButton(
                    text = DaioTheme.strings.cancelLabel,
                    enabled = !googleConnecting,
                    onClick = { showGoogleConnectDialog = false },
                    variant = DaioButtonVariant.Secondary,
                )
            }
        }
    }
}
