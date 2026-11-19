package com.beckarby.daio.feature.auth.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.feature.auth.presentation.LinkSentUiState
import com.beckarby.daio.feature.auth.ui.components.AuthInfoCard

/**
 * 05_Enlace_enviado
 */
@Composable
internal fun LinkSentScreen(
    state: LinkSentUiState,
    onBackClick: () -> Unit,
    onBackToLoginClick: () -> Unit,
    onResendClick: () -> Unit,
    onSimulateOpenResetLinkClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = "Recuperar contraseña",
                onBackClick = onBackClick,
                backContentDescription = "Volver",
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = DaioSpacing.lg, vertical = DaioSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = DaioIcons.MailCheck,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(36.dp),
                    )
                }

                Spacer(Modifier.height(DaioSpacing.lg))

                Text(
                    text = "Enlace enviado",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(DaioSpacing.sm))

                Text(
                    text = "Se envió un enlace para restablecer la contraseña a:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(DaioSpacing.sm))

                Text(
                    text = state.email,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(DaioSpacing.xl))

                AuthInfoCard(
                    title = "¿No lo recibiste?",
                    bullets = listOf(
                        "Revisa la carpeta de correo no deseado.",
                        "Verifica que el correo sea el correcto.",
                        "Puedes solicitar un nuevo enlace.",
                    ),
                )

                if (state.message != null) {
                    Spacer(Modifier.height(DaioSpacing.sm))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(DaioSpacing.xl))

                DaioButton(
                    text = "Volver a iniciar sesión",
                    onClick = onBackToLoginClick,
                    variant = DaioButtonVariant.Primary,
                )

                Spacer(Modifier.height(DaioSpacing.md))

                DaioButton(
                    text = if (state.isResending) "Reenviando..." else "Reenviar enlace",
                    onClick = onResendClick,
                    enabled = state.canResend,
                    variant = DaioButtonVariant.Secondary,
                )

                Spacer(Modifier.height(DaioSpacing.sm))

                val formattedSeconds = state.secondsRemaining.toString().padStart(2, '0')
                Text(
                    text = if (state.secondsRemaining > 0) {
                        "Podrás reenviarlo en 00:$formattedSeconds"
                    } else {
                        "Ya puedes reenviar el enlace"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(DaioSpacing.xs))
                TextButton(onClick = onSimulateOpenResetLinkClick) {
                    Text(
                        text = "Simular apertura del enlace",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}
