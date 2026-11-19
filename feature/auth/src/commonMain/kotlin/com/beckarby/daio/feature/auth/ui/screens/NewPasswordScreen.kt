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
import com.beckarby.daio.feature.auth.presentation.NewPasswordUiState
import com.beckarby.daio.feature.auth.ui.components.AuthLabeledField
import com.beckarby.daio.feature.auth.ui.components.AuthScreenHeader
import com.beckarby.daio.feature.auth.ui.components.PasswordRequirementsCard

/**
 * 06_Nueva_contrasena
 */
@Composable
internal fun NewPasswordScreen(
    state: NewPasswordUiState,
    onBackClick: () -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onSubmitClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = "Nueva contraseña",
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
                    title = "Crear nueva contraseña",
                    subtitle = "Ingresa la nueva contraseña de tu cuenta. Debe ser distinta de la anterior.",
                )

                if (state.generalError != null) {
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioBanner(
                        message = state.generalError,
                        variant = DaioBannerVariant.Error,
                    )
                }

                Spacer(Modifier.height(DaioSpacing.lg))

                AuthLabeledField(label = "Nueva contraseña") {
                    DaioTextField(
                        value = state.password,
                        onValueChange = onPasswordChange,
                        placeholder = "Mínimo 8 caracteres",
                        errorText = state.passwordError,
                        isPassword = true,
                        passwordToggleContentDescription = "Mostrar u ocultar contraseña",
                        leadingIcon = { Icon(DaioIcons.Lock, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next,
                        ),
                    )
                }

                Spacer(Modifier.height(DaioSpacing.md))

                PasswordRequirementsCard(
                    validation = state.passwordValidation,
                    showCheckCircles = true,
                )

                Spacer(Modifier.height(DaioSpacing.md))

                AuthLabeledField(label = "Confirmar nueva contraseña") {
                    DaioTextField(
                        value = state.confirmPassword,
                        onValueChange = onConfirmPasswordChange,
                        placeholder = "Repite la contraseña",
                        errorText = state.confirmPasswordError,
                        isPassword = true,
                        passwordToggleContentDescription = "Mostrar u ocultar contraseña",
                        leadingIcon = { Icon(DaioIcons.Lock, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                    )
                }

                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(DaioSpacing.xl))

                DaioButton(
                    text = if (state.isLoading) "Guardando..." else "Guardar contraseña",
                    onClick = onSubmitClick,
                    enabled = !state.isLoading,
                    variant = DaioButtonVariant.Primary,
                )

                Spacer(Modifier.height(DaioSpacing.md))

                DaioButton(
                    text = "Cancelar",
                    onClick = onCancelClick,
                    variant = DaioButtonVariant.Secondary,
                )
            }
        }
    }
}
