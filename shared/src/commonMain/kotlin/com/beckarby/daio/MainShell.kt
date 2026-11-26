package com.beckarby.daio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.beckarby.daio.core.common.ActivePeriod
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.designsystem.components.DaioBanner
import com.beckarby.daio.core.designsystem.components.DaioBannerVariant
import com.beckarby.daio.core.designsystem.components.DaioBottomBar
import com.beckarby.daio.core.designsystem.components.DaioBottomBarItem
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.platform.ConnectivityMonitor
import com.beckarby.daio.core.sync.SyncStatus
import com.beckarby.daio.feature.academic.domain.repository.AcademicRepository
import com.beckarby.daio.feature.academic.domain.repository.AcademicSummaryRepository
import com.beckarby.daio.feature.academic.domain.repository.DocumentRepository
import com.beckarby.daio.feature.academic.domain.repository.PensumRepository
import com.beckarby.daio.feature.academic.navigation.AcademicFlow
import com.beckarby.daio.feature.academic.navigation.SummaryFlow
import com.beckarby.daio.feature.planning.domain.repository.CalendarRepository
import com.beckarby.daio.feature.planning.domain.repository.PlanningRepository
import com.beckarby.daio.feature.planning.navigation.CalendarFlow
import com.beckarby.daio.feature.planning.navigation.PlanningFlow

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
    clock: DaioClock,
    syncStatus: SyncStatus,
    onSyncNowClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onSimulate401Click: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(MainTab.Summary) }
    var hideMainChrome by remember { mutableStateOf(false) }

    val bottomItems = remember {
        listOf(
            DaioBottomBarItem(MainTab.Summary.id, MainTab.Summary.label) {
                Icon(DaioIcons.SummaryGrid, contentDescription = null)
            },
            DaioBottomBarItem(MainTab.Subjects.id, MainTab.Subjects.label) {
                Icon(DaioIcons.BookOpen, contentDescription = null)
            },
            DaioBottomBarItem(MainTab.Tasks.id, MainTab.Tasks.label) {
                Icon(DaioIcons.TaskCheck, contentDescription = null)
            },
            DaioBottomBarItem(MainTab.Calendar.id, MainTab.Calendar.label) {
                Icon(DaioIcons.Calendar, contentDescription = null)
            },
            DaioBottomBarItem(MainTab.Settings.id, MainTab.Settings.label) {
                Icon(DaioIcons.Settings, contentDescription = null)
            },
        )
    }

    val isFlowTab = selectedTab == MainTab.Summary ||
        selectedTab == MainTab.Subjects ||
        selectedTab == MainTab.Tasks ||
        selectedTab == MainTab.Calendar

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (!hideMainChrome || !isFlowTab) {
                DaioTopBar(
                    title = selectedTab.label,
                    centered = true,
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
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                SyncStatusBanner(
                    status = syncStatus,
                    onSyncNowClick = onSyncNowClick,
                    modifier = Modifier.padding(horizontal = DaioSpacing.lg, vertical = DaioSpacing.sm),
                )

                if (selectedTab == MainTab.Summary) {
                    SummaryFlow(
                        userId = userId,
                        summaryRepository = summaryRepository,
                        activePeriodStore = activePeriodStore,
                        onSubScreenChanged = { hideMainChrome = it },
                    )
                } else if (selectedTab == MainTab.Subjects) {
                    AcademicFlow(
                        userId = userId,
                        repository = academicRepository,
                        pensumRepository = pensumRepository,
                        documentRepository = documentRepository,
                        connectivityMonitor = connectivityMonitor,
                        activePeriodStore = activePeriodStore,
                        onSubScreenChanged = { hideMainChrome = it },
                    )
                } else if (selectedTab == MainTab.Tasks) {
                    PlanningFlow(
                        userId = userId,
                        repository = planningRepository,
                        activePeriodStore = activePeriodStore,
                        onSubScreenChanged = { hideMainChrome = it },
                    )
                } else if (selectedTab == MainTab.Calendar) {
                    CalendarFlow(
                        userId = userId,
                        calendarRepository = calendarRepository,
                        planningRepository = planningRepository,
                        activePeriodStore = activePeriodStore,
                        clock = clock,
                        onSubScreenChanged = { hideMainChrome = it },
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .padding(DaioSpacing.xl),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        DaioStatusBadge(
                            level = DaioStatusLevel.Info,
                            label = "${activePeriod.name} · Semana ${activePeriod.currentWeek} de ${activePeriod.totalWeeks}",
                        )
                        Spacer(Modifier.height(DaioSpacing.md))
                        Text(
                            text = selectedTab.label,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(DaioSpacing.sm))
                        Text(
                            text = when (selectedTab) {
                                MainTab.Summary -> "Sección de Resumen lista para conectar en Fase 6."
                                MainTab.Subjects -> ""
                                MainTab.Tasks -> "Sección de Tareas lista para Fase 4."
                                MainTab.Calendar -> "Sección de Calendario y Eventos lista para Fase 5."
                                MainTab.Settings -> "Ajustes, sincronización y sesión."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        if (selectedTab == MainTab.Settings) {
                            Spacer(Modifier.height(DaioSpacing.xl))
                            DaioButton(
                                text = "Sincronizar ahora",
                                onClick = onSyncNowClick,
                                variant = DaioButtonVariant.Primary,
                            )
                            Spacer(Modifier.height(DaioSpacing.md))
                            DaioButton(
                                text = "Simular sesión expirada (401)",
                                onClick = onSimulate401Click,
                                variant = DaioButtonVariant.Secondary,
                            )
                            Spacer(Modifier.height(DaioSpacing.md))
                            DaioButton(
                                text = "Cerrar sesión",
                                onClick = onLogoutClick,
                                variant = DaioButtonVariant.Destructive,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncStatusBanner(
    status: SyncStatus,
    onSyncNowClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (status) {
        SyncStatus.Synced -> Unit
        SyncStatus.Syncing -> DaioBanner(
            message = "Sincronizando cambios...",
            variant = DaioBannerVariant.Info,
            modifier = modifier,
        )
        is SyncStatus.Pending -> DaioBanner(
            message = "Pendiente (${status.count} cambios)",
            variant = DaioBannerVariant.Warning,
            actionLabel = "Sincronizar",
            onActionClick = onSyncNowClick,
            modifier = modifier,
        )
        SyncStatus.Offline -> DaioBanner(
            message = "Sin conexión. Los cambios se guardan localmente.",
            variant = DaioBannerVariant.Warning,
            modifier = modifier,
        )
        is SyncStatus.Error -> DaioBanner(
            message = status.message,
            variant = DaioBannerVariant.Error,
            actionLabel = "Reintentar",
            onActionClick = onSyncNowClick,
            modifier = modifier,
        )
    }
}
