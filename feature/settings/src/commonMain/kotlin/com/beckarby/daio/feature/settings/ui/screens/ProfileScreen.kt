package com.beckarby.daio.feature.settings.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioProgressBar
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.core.platform.createPlatformFilePicker
import com.beckarby.daio.core.sync.SyncStatus
import com.beckarby.daio.feature.settings.domain.model.UserProfile
import com.beckarby.daio.feature.settings.presentation.summaryLabel
import kotlinx.coroutines.launch

/**
 * 20_Perfil_de_usuario
 */
@Composable
internal fun ProfileScreen(
    draft: UserProfile,
    syncStatus: SyncStatus,
    isRemoteAccount: Boolean,
    onCreateAccountClick: () -> Unit,
    onBackClick: () -> Unit,
    onUpdateDraft: ((UserProfile) -> UserProfile) -> Unit,
    onUploadPhoto: ((localPath: String, fileName: String) -> Unit)? = null,
    onChangePasswordClick: () -> Unit,
    onSaveClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filePicker = remember { createPlatformFilePicker() }
    val scope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }

    val strings = DaioTheme.strings
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = strings.profileTitle,
                onBackClick = onBackClick,
                backContentDescription = strings.backLabel,
                actions = {
                    TextButton(onClick = onSaveClick) {
                        Text(strings.saveButton)
                    }
                },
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
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.lg),
            ) {
                // Avatar & Name Card
                DaioCard(variant = DaioCardVariant.Filled) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = DaioIcons.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(40.dp),
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                            ) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            val picked = filePicker.pickFile()
                                            if (picked != null) {
                                                onUpdateDraft { it.copy(photoPath = picked.uriOrPath) }
                                                onUploadPhoto?.invoke(picked.uriOrPath, picked.name)
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = DaioIcons.Camera,
                                        contentDescription = "Cambiar foto",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }

                        Text(
                            text = draft.fullName.ifBlank { "Estudiante DAIO" },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                        if (!draft.photoPath.isNullOrBlank()) {
                            Text(
                                text = "Foto: ${draft.photoPath.substringAfterLast('/')}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Personal Data
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(
                        text = "DATOS PERSONALES",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioTextField(
                        value = draft.fullName,
                        onValueChange = { v -> onUpdateDraft { it.copy(fullName = v) } },
                        label = "Nombres y Apellidos",
                    )
                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioTextField(
                        value = draft.email,
                        onValueChange = { v -> onUpdateDraft { it.copy(email = v) } },
                        label = "Correo Electrónico",
                        placeholder = "correo@ejemplo.com",
                    )
                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioTextField(
                        value = draft.phone,
                        onValueChange = { v -> onUpdateDraft { it.copy(phone = v) } },
                        label = "Teléfono Móvil",
                    )
                }

                // Academic Info
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(
                        text = "INFORMACIÓN ACADÉMICA",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioTextField(
                        value = draft.programName,
                        onValueChange = { v -> onUpdateDraft { it.copy(programName = v) } },
                        label = "Programa Académico",
                    )
                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioTextField(
                        value = draft.currentSemesterLabel,
                        onValueChange = { v -> onUpdateDraft { it.copy(currentSemesterLabel = v) } },
                        label = "Semestre Actual",
                    )
                }

                // Credentials & Security (20_Perfil_de_usuario)
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(
                        text = "CREDENCIALES Y SEGURIDAD",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(DaioSpacing.sm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.changePasswordTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(
                                text = "Actualiza tu contraseña de acceso",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = onChangePasswordClick) {
                            Text("Cambiar >")
                        }
                    }
                }

                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(
                        text = strings.cloudSyncTitle.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(4.dp))
                    if (isRemoteAccount) {
                        Text(
                            text = syncStatus.summaryLabel(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings.autoSyncHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(DaioSpacing.sm))
                        val syncProgress = when (syncStatus) {
                            SyncStatus.Synced -> 1f
                            SyncStatus.Syncing -> 0.7f
                            is SyncStatus.Pending -> 0.5f
                            else -> 0.25f
                        }
                        DaioProgressBar(
                            progress = syncProgress,
                            label = strings.moduleStatusLabel,
                            valueText = if (syncStatus == SyncStatus.Synced) strings.upToDateLabel else strings.pendingLabel,
                        )
                    } else {
                        Text(
                            text = strings.offlineSyncPromoDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(DaioSpacing.sm))
                        DaioButton(
                            text = strings.createAccountButton,
                            onClick = onCreateAccountClick,
                            variant = DaioButtonVariant.Primary,
                        )
                    }
                }

                DaioButton(
                    text = strings.saveChangesButton,
                    onClick = onSaveClick,
                    variant = DaioButtonVariant.Primary,
                )
                DaioButton(
                    text = strings.logoutButton,
                    onClick = onLogoutClick,
                    variant = DaioButtonVariant.Secondary,
                )
                DaioButton(
                    text = strings.deleteAccountButton,
                    onClick = { showDeleteDialog = true },
                    variant = DaioButtonVariant.Destructive,
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar cuenta") },
            text = {
                Text("¿Seguro que deseas eliminar tu cuenta? Se borrarán tus datos locales y se cerrará la sesión.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccountConfirm()
                    },
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancelar") }
            },
        )
    }
}
