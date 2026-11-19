package com.beckarby.daio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioSnackbarHost
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.core.designsystem.theme.DaioThemeId
import com.beckarby.daio.core.designsystem.theme.DaioThemeMode
import com.beckarby.daio.core.platform.InMemorySecureStorage
import com.beckarby.daio.feature.auth.data.LocalAuthRepository
import com.beckarby.daio.feature.auth.navigation.AuthDestination
import com.beckarby.daio.feature.auth.navigation.AuthFlow
import kotlinx.coroutines.launch

@Composable
@Preview
fun App() {
    val secureStorage = remember { InMemorySecureStorage() }
    val authRepository = remember { LocalAuthRepository(secureStorage) }
    val isAuthenticated by authRepository.isAuthenticated.collectAsState(initial = false)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(authRepository) {
        authRepository.sessionExpiredEvents.collect {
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
                AuthenticatedPlaceholder(
                    modifier = Modifier.padding(innerPadding),
                    onLogoutClick = { scope.launch { authRepository.logout() } },
                    onSimulate401Click = { scope.launch { authRepository.simulateSessionExpired() } },
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedPlaceholder(
    onLogoutClick: () -> Unit,
    onSimulate401Click: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = "Resumen",
                centered = true,
            )
        },
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(DaioSpacing.xl),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Sesión iniciada",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Spacer(Modifier.height(DaioSpacing.sm))
                Text(
                    text = "Aquí irá la pantalla de Resumen en la Fase 2.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(DaioSpacing.xl))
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
