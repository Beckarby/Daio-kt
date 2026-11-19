package com.beckarby.daio

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.beckarby.daio.core.common.SystemDaioClock
import com.beckarby.daio.core.database.DatabaseDriverFactory
import com.beckarby.daio.core.database.createDaioDatabase
import com.beckarby.daio.core.designsystem.components.DaioSnackbarHost
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.core.designsystem.theme.DaioThemeId
import com.beckarby.daio.core.designsystem.theme.DaioThemeMode
import com.beckarby.daio.core.network.SessionExpiryBus
import com.beckarby.daio.core.platform.MutableConnectivityMonitor
import com.beckarby.daio.core.platform.createPersistentSecureStorage
import com.beckarby.daio.core.sync.InMemoryTeacherSyncGateway
import com.beckarby.daio.core.sync.SyncEngine
import com.beckarby.daio.feature.auth.data.LocalAuthRepository
import com.beckarby.daio.feature.auth.navigation.AuthDestination
import com.beckarby.daio.feature.auth.navigation.AuthFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

@Composable
@Preview
fun App() {
    val secureStorage = remember { createPersistentSecureStorage() }
    val sessionExpiryBus = remember { SessionExpiryBus() }
    val authRepository = remember { LocalAuthRepository(secureStorage) }
    val connectivityMonitor = remember { MutableConnectivityMonitor(initialOnline = true) }
    val database = remember { createDaioDatabase(DatabaseDriverFactory().createDriver()) }
    val syncEngine = remember {
        SyncEngine(
            database = database,
            teacherGateway = InMemoryTeacherSyncGateway(),
            connectivityMonitor = connectivityMonitor,
            clock = SystemDaioClock(),
        )
    }

    val isAuthenticated by authRepository.isAuthenticated.collectAsState(initial = false)
    val syncStatus by syncEngine.status.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(authRepository, sessionExpiryBus) {
        merge(authRepository.sessionExpiredEvents, sessionExpiryBus.events).collect {
            snackbarHostState.showSnackbar("Tu sesión expiró (401). Inicia sesión nuevamente.")
        }
    }

    DaioTheme(
        themeId = DaioThemeId.Monochrome,
        themeMode = DaioThemeMode.Light,
    ) {
        Scaffold(
            snackbarHost = { DaioSnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            if (!isAuthenticated) {
                AuthFlow(
                    repository = authRepository,
                    onAuthenticated = {},
                    initialDestination = AuthDestination.Welcome,
                )
            } else {
                MainShell(
                    syncStatus = syncStatus,
                    onSyncNowClick = { scope.launch { syncEngine.syncNow("local-user") } },
                    onLogoutClick = { scope.launch { authRepository.logout() } },
                    onSimulate401Click = { scope.launch { authRepository.simulateSessionExpired() } },
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}
