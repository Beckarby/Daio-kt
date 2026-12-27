package com.beckarby.daio.feature.settings.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.platform.createPlatformFileSaver
import kotlinx.coroutines.launch
import com.beckarby.daio.core.designsystem.components.DaioBanner
import com.beckarby.daio.core.designsystem.components.DaioBannerVariant
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioProgressBar
import com.beckarby.daio.core.designsystem.components.DaioSegmentedControl
import com.beckarby.daio.core.designsystem.components.DaioSwitch
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.core.designsystem.theme.DaioThemeMode
import com.beckarby.daio.core.sync.SyncStatus
import com.beckarby.daio.feature.settings.domain.model.AppLanguage
import com.beckarby.daio.feature.settings.domain.model.CalendarInitialView
import com.beckarby.daio.feature.settings.domain.model.FontScalePreset
import com.beckarby.daio.feature.settings.presentation.BackupDialogState
import com.beckarby.daio.feature.settings.presentation.SettingsUiState
import com.beckarby.daio.feature.settings.presentation.summaryLabel
import com.beckarby.daio.feature.settings.ui.components.ProfileAvatarImage

/**
 * 21_Configuracion
 */
@Composable
internal fun SettingsScreen(
    state: SettingsUiState,
    syncStatus: SyncStatus,
    isRemoteAccount: Boolean,
    googleConnected: Boolean,
    backupDialog: BackupDialogState?,
    onOpenProfileClick: () -> Unit,
    onOpenThemesClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onToggleGoogleCalendar: (Boolean) -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onTogglePushNotifications: (Boolean) -> Unit,
    onToggleReminderAlerts: (Boolean) -> Unit,
    onThemeModeSelected: (DaioThemeMode) -> Unit,
    onFontScaleSelected: (FontScalePreset) -> Unit,
    onCalendarInitialViewSelected: (CalendarInitialView) -> Unit,
    onExportBackupClick: () -> Unit,
    onRestoreBackupClick: () -> Unit,
    onBackupJsonChange: (String) -> Unit,
    onConfirmRestoreBackup: () -> Unit,
    onDismissBackupDialog: () -> Unit,
    onDismissStatusMessage: () -> Unit,
    onUpdateActivePeriod: ((name: String, totalWeeks: Int, currentWeek: Int) -> Unit)? = null,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs = state.preferences
    val strings = DaioTheme.strings
    val clipboardManager = LocalClipboardManager.current
    val fileSaver = remember { createPlatformFileSaver() }
    val scope = rememberCoroutineScope()
    var backupFeedback by remember(backupDialog) { mutableStateOf<String?>(null) }
    var showPeriodDialog by remember { mutableStateOf(false) }
    var periodNameDraft by remember { mutableStateOf("") }
    var totalWeeksDraft by remember { mutableStateOf("") }
    var currentWeekDraft by remember { mutableStateOf("") }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = DaioSpacing.lg,
                end = DaioSpacing.lg,
                top = DaioSpacing.sm,
                bottom = DaioSpacing.lg,
            ),
            verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
        ) {
            if (state.statusMessage != null) {
                item {
                    DaioBanner(
                        message = state.statusMessage,
                        variant = DaioBannerVariant.Info,
                        actionLabel = "Cerrar",
                        onActionClick = onDismissStatusMessage,
                    )
                }
            }

            // Profile Card
            item {
                DaioCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenProfileClick),
                    variant = DaioCardVariant.Filled,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProfileAvatarImage(
                            photoPath = state.profile.photoPath,
                            size = 48.dp,
                        )
                        Spacer(Modifier.width(DaioSpacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.profile.fullName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = state.profile.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = strings.profileLinkLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Cloud Sync Card
            item {
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(
                        text = strings.cloudSyncTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(4.dp))
                    if (isRemoteAccount) {
                        Text(
                            text = syncStatus.summaryLabel(strings),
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
                        Spacer(Modifier.height(DaioSpacing.md))
                        if (googleConnected) {
                            Text(
                                text = strings.googleCalendarConnected,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.height(DaioSpacing.xs))
                            DaioButton(
                                text = strings.disconnectGoogleCalendar,
                                onClick = { onToggleGoogleCalendar(false) },
                                variant = DaioButtonVariant.Secondary,
                            )
                        } else {
                            DaioButton(
                                text = strings.connectGoogleCalendar,
                                onClick = { onToggleGoogleCalendar(true) },
                                variant = DaioButtonVariant.Primary,
                            )
                        }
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
            }

            // General Settings
            item {
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(
                        text = strings.generalSettingsTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(DaioSpacing.sm))

                    Text(strings.systemLanguage, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    DaioSegmentedControl(
                        options = AppLanguage.entries.map { it.label },
                        selectedIndex = AppLanguage.entries.indexOf(prefs.language),
                        onOptionSelected = { onLanguageSelected(AppLanguage.entries[it]) },
                    )

                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioSwitch(
                        checked = prefs.pushNotificationsEnabled,
                        onCheckedChange = onTogglePushNotifications,
                        label = strings.pushNotificationsLabel,
                    )

                    if (state.activePeriod != null) {
                        Spacer(Modifier.height(DaioSpacing.xs))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${strings.tr("Ciclo Académico Actual", "Current Academic Term")}: ${state.activePeriod.name} · ${strings.tr("Semana", "Week")} ${state.activePeriod.currentWeek} ${strings.tr("de", "of")} ${state.activePeriod.totalWeeks}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            if (onUpdateActivePeriod != null) {
                                TextButton(
                                    onClick = {
                                        periodNameDraft = state.activePeriod.name
                                        totalWeeksDraft = state.activePeriod.totalWeeks.toString()
                                        currentWeekDraft = state.activePeriod.currentWeek.toString()
                                        showPeriodDialog = true
                                    },
                                ) {
                                    Text(strings.tr("Editar", "Edit"))
                                }
                            }
                        }
                    }
                }
            }

            // Visual Appearance & Typography
            item {
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(
                        text = strings.visualAppearanceTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(DaioSpacing.sm))

                    Text(strings.interfaceThemeLabel, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    val modes = listOf(
                        DaioThemeMode.Light to strings.modeLight,
                        DaioThemeMode.Dark to strings.modeDark,
                        DaioThemeMode.Auto to strings.modeAuto,
                    )
                    DaioSegmentedControl(
                        options = modes.map { it.second },
                        selectedIndex = modes.indexOfFirst { it.first == prefs.themeMode }.coerceAtLeast(0),
                        onOptionSelected = { onThemeModeSelected(modes[it].first) },
                    )

                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioButton(
                        text = "${strings.exploreThemes} (${prefs.themeId.name})",
                        onClick = onOpenThemesClick,
                        variant = DaioButtonVariant.Secondary,
                    )

                    Spacer(Modifier.height(DaioSpacing.md))
                    Text(
                        text = "${strings.fontSizeLabel} (${prefs.fontScalePreset.label})",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    DaioSegmentedControl(
                        options = FontScalePreset.entries.map { it.label },
                        selectedIndex = FontScalePreset.entries.indexOf(prefs.fontScalePreset),
                        onOptionSelected = { onFontScaleSelected(FontScalePreset.entries[it]) },
                    )
                }
            }

            // App Preferences + Backup & Restore
            item {
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(
                        text = strings.appPreferencesTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioSwitch(
                        checked = prefs.reminderAlertsEnabled,
                        onCheckedChange = onToggleReminderAlerts,
                        label = strings.reminderAlertsLabel,
                    )
                    Spacer(Modifier.height(DaioSpacing.sm))
                    Text(strings.calendarInitialViewLabel, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    DaioSegmentedControl(
                        options = CalendarInitialView.entries.map { it.label },
                        selectedIndex = CalendarInitialView.entries.indexOf(prefs.calendarInitialView),
                        onOptionSelected = { onCalendarInitialViewSelected(CalendarInitialView.entries[it]) },
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.backupAndRestoreTitle, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text(
                                strings.backupAndRestoreDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row {
                            IconButton(onClick = onExportBackupClick) {
                                Icon(DaioIcons.Download, contentDescription = "Exportar respaldo JSON")
                            }
                            IconButton(onClick = onRestoreBackupClick) {
                                Icon(DaioIcons.Upload, contentDescription = "Restaurar respaldo JSON")
                            }
                        }
                    }
                }
            }

            // Session actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                    DaioButton(
                        text = strings.logoutButton,
                        onClick = onLogoutClick,
                        variant = DaioButtonVariant.Destructive,
                    )
                    Text(
                        text = "PLATAFORMA ACADÉMICA ESTUDIANTIL · DAIO v2.4.0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = DaioSpacing.sm),
                    )
                }
            }
        }
    }

    if (backupDialog != null) {
        AlertDialog(
            onDismissRequest = onDismissBackupDialog,
            title = { Text(if (backupDialog.isExport) "Respaldo JSON" else "Restaurar desde JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                    DaioTextField(
                        value = backupDialog.jsonText,
                        onValueChange = { if (!backupDialog.isExport) onBackupJsonChange(it) },
                        label = if (backupDialog.isExport) "Respaldo JSON" else "Pega aquí tu JSON de respaldo",
                        singleLine = false,
                    )
                    if (backupDialog.isExport) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                        ) {
                            DaioButton(
                                text = strings.downloadJsonButton,
                                onClick = {
                                    scope.launch {
                                        val savedPath = fileSaver.saveTextFile(
                                            suggestedName = "daio-respaldo.json",
                                            content = backupDialog.jsonText,
                                        )
                                        backupFeedback = if (savedPath != null) {
                                            "Guardado en: $savedPath"
                                        } else {
                                            "Descarga cancelada"
                                        }
                                    }
                                },
                                variant = DaioButtonVariant.Primary,
                                modifier = Modifier.weight(1f),
                            )
                            DaioButton(
                                text = strings.copyAllButton,
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(backupDialog.jsonText))
                                    backupFeedback = "JSON copiado al portapapeles"
                                },
                                variant = DaioButtonVariant.Secondary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    if (backupFeedback != null) {
                        Text(
                            text = backupFeedback!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (backupDialog.error != null) {
                        Text(
                            text = backupDialog.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                if (backupDialog.isExport) {
                    TextButton(onClick = onDismissBackupDialog) { Text("Listo") }
                } else {
                    TextButton(onClick = onConfirmRestoreBackup) { Text("Restaurar") }
                }
            },
            dismissButton = {
                if (!backupDialog.isExport) {
                    TextButton(onClick = onDismissBackupDialog) { Text("Cancelar") }
                }
            },
        )
    }

    if (showPeriodDialog && onUpdateActivePeriod != null) {
        AlertDialog(
            onDismissRequest = { showPeriodDialog = false },
            title = { Text(strings.tr("Editar período académico", "Edit academic period")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                    DaioTextField(
                        value = periodNameDraft,
                        onValueChange = { periodNameDraft = it },
                        label = strings.tr("Nombre del período", "Period name"),
                    )
                    DaioTextField(
                        value = totalWeeksDraft,
                        onValueChange = { totalWeeksDraft = it.filter(Char::isDigit).take(2) },
                        label = strings.tr("Duración (semanas)", "Duration (weeks)"),
                    )
                    DaioTextField(
                        value = currentWeekDraft,
                        onValueChange = { currentWeekDraft = it.filter(Char::isDigit).take(2) },
                        label = strings.tr("Semana actual", "Current week"),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = periodNameDraft.isNotBlank(),
                    onClick = {
                        val total = (totalWeeksDraft.toIntOrNull() ?: state.activePeriod?.totalWeeks ?: 16).coerceIn(1, 52)
                        val current = (currentWeekDraft.toIntOrNull() ?: state.activePeriod?.currentWeek ?: 1).coerceIn(1, total)
                        onUpdateActivePeriod(periodNameDraft.trim(), total, current)
                        showPeriodDialog = false
                    },
                ) {
                    Text(strings.tr("Guardar", "Save"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPeriodDialog = false }) {
                    Text(strings.cancelLabel)
                }
            },
        )
    }
}
