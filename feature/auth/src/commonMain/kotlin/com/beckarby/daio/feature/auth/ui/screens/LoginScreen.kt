package com.beckarby.daio.feature.auth.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioBanner
import com.beckarby.daio.core.designsystem.components.DaioBannerVariant
import com.beckarby.daio.core.designsystem.components.DaioBrandLogo
import com.beckarby.daio.core.designsystem.theme.daioBrandFontFamily
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCheckbox
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.feature.auth.presentation.LoginUiState
import com.beckarby.daio.feature.auth.ui.components.AuthLabeledField
import com.beckarby.daio.feature.auth.ui.components.AuthOrDivider
import com.beckarby.daio.feature.auth.ui.components.AuthScreenHeader

/**
 * 02_Iniciar_sesion
 */
@Composable
internal fun LoginScreen(
    state: LoginUiState,
    onBackClick: () -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRememberSessionChange: (Boolean) -> Unit,
    onForgotPasswordClick: () -> Unit,
    onSubmitClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = "Iniciar sesión",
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
                    .padding(horizontal = DaioSpacing.lg, vertical = DaioSpacing.lg),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DaioBrandLogo(size = 44.dp, contentDescription = "Daio")
                    Spacer(Modifier.width(DaioSpacing.md))
                    Text(
                        text = "Daio",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = daioBrandFontFamily(),
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                Spacer(Modifier.height(DaioSpacing.lg))

                AuthScreenHeader(
                    title = "Iniciar sesión",
                    subtitle = "Ingresa con tu correo electrónico y tu contraseña.",
                )

                if (state.generalError != null) {
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioBanner(
                        message = state.generalError,
                        variant = DaioBannerVariant.Error,
                    )
                }

                Spacer(Modifier.height(DaioSpacing.lg))

                AuthLabeledField(label = "Correo electrónico") {
                    DaioTextField(
                        value = state.email,
                        onValueChange = onEmailChange,
                        placeholder = "correo@ejemplo.com",
                        errorText = state.emailError,
                        leadingIcon = { Icon(DaioIcons.Mail, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                    )
                }

                Spacer(Modifier.height(DaioSpacing.md))

                AuthLabeledField(label = "Contraseña") {
                    DaioTextField(
                        value = state.password,
                        onValueChange = onPasswordChange,
                        placeholder = "••••••••",
                        errorText = state.passwordError,
                        isPassword = true,
                        passwordToggleContentDescription = "Mostrar u ocultar contraseña",
                        leadingIcon = { Icon(DaioIcons.Lock, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                    )
                }

                Spacer(Modifier.height(DaioSpacing.sm))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    DaioCheckbox(
                        checked = state.rememberSession,
                        onCheckedChange = onRememberSessionChange,
                        label = "Recordar sesión",
                    )
                    Text(
                        text = "¿Olvidaste tu contraseña?",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clickable(onClick = onForgotPasswordClick)
                            .padding(vertical = DaioSpacing.sm),
                    )
                }

                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(DaioSpacing.xl))

                DaioButton(
                    text = if (state.isLoading) "Iniciando sesión..." else "Iniciar sesión",
                    onClick = onSubmitClick,
                    enabled = !state.isLoading,
                    variant = DaioButtonVariant.Primary,
                )

                Spacer(Modifier.height(DaioSpacing.md))
                AuthOrDivider()
                Spacer(Modifier.height(DaioSpacing.md))

                Text(
                    text = "¿No tienes cuenta?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(Modifier.height(DaioSpacing.sm))
                DaioButton(
                    text = "Crear cuenta",
                    onClick = onCreateAccountClick,
                    variant = DaioButtonVariant.Secondary,
                )
            }
        }
    }
}
