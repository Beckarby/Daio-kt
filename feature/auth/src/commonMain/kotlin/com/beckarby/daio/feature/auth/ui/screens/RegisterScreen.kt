package com.beckarby.daio.feature.auth.ui.screens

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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import com.beckarby.daio.core.designsystem.components.DaioBanner
import com.beckarby.daio.core.designsystem.components.DaioBannerVariant
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCheckbox
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.feature.auth.presentation.RegisterUiState
import com.beckarby.daio.feature.auth.ui.components.AuthLabeledField
import com.beckarby.daio.feature.auth.ui.components.AuthScreenHeader
import com.beckarby.daio.feature.auth.ui.components.PasswordRequirementsCard

/**
 * 03_Crear_cuenta
 */
@Composable
internal fun RegisterScreen(
    state: RegisterUiState,
    onBackClick: () -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onTermsChange: (Boolean) -> Unit,
    onSubmitClick: () -> Unit,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = "Crear cuenta",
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
                    title = "Crear cuenta",
                    subtitle = "Completa los datos para registrarte. Podrás editarlos después en tu perfil.",
                )

                if (state.generalError != null) {
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioBanner(
                        message = state.generalError,
                        variant = DaioBannerVariant.Error,
                    )
                }

                Spacer(Modifier.height(DaioSpacing.lg))

                AuthLabeledField(label = "Nombre y apellido") {
                    DaioTextField(
                        value = state.fullName,
                        onValueChange = onNameChange,
                        placeholder = "Ej. Juan Pérez",
                        errorText = state.fullNameError,
                        leadingIcon = { Icon(DaioIcons.Person, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )
                }

                Spacer(Modifier.height(DaioSpacing.md))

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
                    showCheckCircles = false,
                )

                Spacer(Modifier.height(DaioSpacing.md))

                AuthLabeledField(label = "Confirmar contraseña") {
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

                Spacer(Modifier.height(DaioSpacing.md))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DaioCheckbox(
                        checked = state.acceptedTerms,
                        onCheckedChange = onTermsChange,
                    )
                    Spacer(Modifier.width(DaioSpacing.xs))
                    val termsText = buildAnnotatedString {
                        append("Acepto los ")
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline,
                            ),
                        ) {
                            append("Términos de uso")
                        }
                        append(" y la ")
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline,
                            ),
                        ) {
                            append("Política de privacidad")
                        }
                        append(".")
                    }
                    Text(
                        text = termsText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (state.termsError != null) {
                    Text(
                        text = state.termsError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = DaioSpacing.sm),
                    )
                }

                Spacer(Modifier.height(DaioSpacing.xl))

                DaioButton(
                    text = if (state.isLoading) "Creando cuenta..." else "Crear cuenta",
                    onClick = onSubmitClick,
                    enabled = !state.isLoading,
                    variant = DaioButtonVariant.Primary,
                )

                Spacer(Modifier.height(DaioSpacing.md))

                Text(
                    text = "¿Ya tienes una cuenta?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(Modifier.height(DaioSpacing.sm))
                DaioButton(
                    text = "Iniciar sesión",
                    onClick = onLoginClick,
                    variant = DaioButtonVariant.Secondary,
                )
            }
        }
    }
}
