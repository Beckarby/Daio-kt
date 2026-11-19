package com.beckarby.daio.feature.auth.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.beckarby.daio.core.designsystem.components.DaioBanner
import com.beckarby.daio.core.designsystem.components.DaioBannerVariant
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.feature.auth.presentation.ForgotPasswordUiState
import com.beckarby.daio.feature.auth.ui.components.AuthInfoCard
import com.beckarby.daio.feature.auth.ui.components.AuthLabeledField
import com.beckarby.daio.feature.auth.ui.components.AuthScreenHeader

/**
 * 04_Recuperar_contrasena
 */
@Composable
internal fun ForgotPasswordScreen(
    state: ForgotPasswordUiState,
    onBackClick: () -> Unit,
    onEmailChange: (String) -> Unit,
    onSubmitClick: () -> Unit,
    onBackToLoginClick: () -> Unit,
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
                    .padding(horizontal = DaioSpacing.lg, vertical = DaioSpacing.lg),
            ) {
                AuthScreenHeader(
                    title = "Recuperar contraseña",
                    subtitle = "Ingresa el correo electrónico de tu cuenta. Se enviará un enlace para restablecer tu contraseña.",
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
                            imeAction = ImeAction.Done,
                        ),
                    )
                }

                Spacer(Modifier.height(DaioSpacing.lg))

                AuthInfoCard(
                    title = "Antes de continuar",
                    bullets = listOf(
                        "El enlace se envía solo si el correo está registrado.",
                        "El enlace tiene una vigencia limitada.",
                        "Revisa también la carpeta de correo no deseado.",
                    ),
                )

                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(DaioSpacing.xl))

                DaioButton(
                    text = if (state.isLoading) "Enviando..." else "Enviar enlace",
                    onClick = onSubmitClick,
                    enabled = !state.isLoading,
                    variant = DaioButtonVariant.Primary,
                )

                Spacer(Modifier.height(DaioSpacing.md))

                DaioButton(
                    text = "Volver a iniciar sesión",
                    onClick = onBackToLoginClick,
                    variant = DaioButtonVariant.Secondary,
                )
            }
        }
    }
}
