package com.beckarby.daio.feature.settings.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme

@Composable
internal fun ChangePasswordScreen(
    onBackClick: () -> Unit,
    onSubmitPassword: (currentPassword: String, newPassword: String, onResult: (String?) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = DaioTheme.strings
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val hasMinLength = newPassword.length >= 8
    val hasUppercase = newPassword.any { it.isUpperCase() }
    val hasLowercase = newPassword.any { it.isLowerCase() }
    val hasDigit = newPassword.any { it.isDigit() }
    val allRequirementsMet = hasMinLength && hasUppercase && hasLowercase && hasDigit

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = strings.changePasswordTitle,
                onBackClick = onBackClick,
                backContentDescription = strings.backLabel,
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
                    .padding(DaioSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
            ) {
                DaioTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it; errorText = null },
                    label = "Contraseña actual",
                    placeholder = "Ingresa tu contraseña actual",
                    isPassword = true,
                    passwordToggleContentDescription = "Mostrar u ocultar contraseña",
                    leadingIcon = { Icon(DaioIcons.Lock, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next,
                    ),
                )

                DaioTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; errorText = null },
                    label = "Nueva contraseña",
                    placeholder = "Mínimo 8 caracteres",
                    isPassword = true,
                    passwordToggleContentDescription = "Mostrar u ocultar contraseña",
                    leadingIcon = { Icon(DaioIcons.Lock, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next,
                    ),
                )

                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(
                        text = "Requisitos de contraseña",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(DaioSpacing.xs))
                    RequirementRow("Al menos 8 caracteres", hasMinLength)
                    RequirementRow("Una letra mayúscula (A-Z)", hasUppercase)
                    RequirementRow("Una letra minúscula (a-z)", hasLowercase)
                    RequirementRow("Un número (0-9)", hasDigit)
                }

                DaioTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; errorText = null },
                    label = "Confirmar nueva contraseña",
                    placeholder = "Repite la nueva contraseña",
                    isPassword = true,
                    passwordToggleContentDescription = "Mostrar u ocultar contraseña",
                    leadingIcon = { Icon(DaioIcons.Lock, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Spacer(Modifier.height(DaioSpacing.sm))
                DaioButton(
                    text = if (isSubmitting) "Actualizando..." else strings.saveChangesButton,
                    enabled = !isSubmitting,
                    onClick = {
                        when {
                            currentPassword.isBlank() -> errorText = "Ingresa tu contraseña actual"
                            !allRequirementsMet -> errorText = "La contraseña no cumple todos los requisitos"
                            newPassword != confirmPassword -> errorText = "Las contraseñas no coinciden"
                            else -> {
                                isSubmitting = true
                                errorText = null
                                onSubmitPassword(currentPassword, newPassword) { err ->
                                    isSubmitting = false
                                    if (err != null) errorText = err
                                }
                            }
                        }
                    },
                    variant = DaioButtonVariant.Primary,
                )
            }
        }
    }
}

@Composable
private fun RequirementRow(label: String, satisfied: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (satisfied) DaioIcons.Check else DaioIcons.Info,
            contentDescription = null,
            tint = if (satisfied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(DaioSpacing.xs))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (satisfied) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
